package fr.emu129.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import javax.sql.DataSource;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;

import fr.emu129.domain.account.AccountDraft;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.PasswordHash;
import fr.emu129.domain.account.SecretChallenge;
import fr.emu129.domain.account.Username;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.guild.GuildEmblem;
import fr.emu129.domain.guild.GuildId;
import fr.emu129.domain.guild.GuildName;
import fr.emu129.domain.house.AccessCode;
import fr.emu129.domain.house.GuildShare;
import fr.emu129.domain.house.HouseChest;
import fr.emu129.domain.house.HouseRights;
import fr.emu129.domain.house.HouseSale;
import fr.emu129.domain.house.OwnedHouse;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemEffect;

/** Maisons possédées et leurs coffres dans une vraie sauvegarde SQLite. */
class JdbcOwnedHouseRepositoryTest {

    private static final int HOUSE = 68;
    private static final int HAT = 2411;
    private static final MapPosition CHEST = new MapPosition(1524, 200);
    private static final AccessCode CODE = new AccessCode("12______");

    @TempDir
    static Path worldDirectory;

    @TempDir
    Path saveDirectory;

    private static JdbcItemTemplateRepository templates;
    private JdbcTemplate save;
    private JdbcOwnedHouseRepository houses;
    private JdbcGuildRepository guilds;
    private JdbcHouseChestRepository chests;
    private AccountId seller;
    private AccountId buyer;

    private static DataSource sqlite(Path file) {
        SQLiteConfig config = new SQLiteConfig();
        config.enforceForeignKeys(true);
        SQLiteDataSource dataSource = new SQLiteDataSource(config);
        dataSource.setUrl("jdbc:sqlite:" + file);
        return dataSource;
    }

    @BeforeAll
    static void migrateWorld() {
        DataSource dataSource = sqlite(worldDirectory.resolve("world.db"));
        Flyway.configure().dataSource(dataSource).locations("classpath:db/world").load().migrate();
        templates = new JdbcItemTemplateRepository(new JdbcTemplate(dataSource));
    }

    @BeforeEach
    void migrateSave() {
        DataSource dataSource = sqlite(saveDirectory.resolve("save.db"));
        Flyway.configure().dataSource(dataSource).locations("classpath:db/save/sqlite").load().migrate();
        save = new JdbcTemplate(dataSource);
        JdbcClient client = JdbcClient.create(dataSource);
        houses = new JdbcOwnedHouseRepository(client);
        guilds = new JdbcGuildRepository(client);
        chests = new JdbcHouseChestRepository(client, templates);
        JdbcAccountRepository accounts = new JdbcAccountRepository(client);
        seller = account(accounts, "vendeur");
        buyer = account(accounts, "acheteur");
    }

    private static AccountId account(JdbcAccountRepository accounts, String name) {
        return accounts.add(new AccountDraft(new Username(name), new PasswordHash("hash"), name,
                new SecretChallenge("Qui ?", "moi"), 0)).id();
    }

    @Test
    void keepsTheOwnerThePriceAndTheCode() {
        assertThat(houses.find(HOUSE)).isEmpty();
        houses.save(OwnedHouse.boughtBy(seller, HOUSE));
        OwnedHouse changed = new OwnedHouse(HOUSE, seller, 250_000, CODE, Optional.empty());
        houses.save(changed);

        assertThat(houses.find(HOUSE)).contains(changed);
        assertThat(houses.findByOwner(seller)).contains(changed);
        assertThat(houses.findByOwner(buyer)).isEmpty();

        houses.save(OwnedHouse.boughtBy(buyer, HOUSE));
        assertThat(houses.findByOwner(seller)).isEmpty();
        assertThat(houses.findByOwner(buyer)).contains(OwnedHouse.boughtBy(buyer, HOUSE));
    }

    @Test
    void keepsWhatIsSharedWithAGuildUntilItEnds() {
        GuildId guild = guilds.add(new GuildName("Les Bouftous"), new GuildEmblem(9, 255, 36, 0)).id();
        OwnedHouse shared = OwnedHouse.boughtBy(seller, HOUSE)
                .withShare(Optional.of(new GuildShare(guild, HouseRights.granted(10))));
        houses.save(shared);

        assertThat(houses.find(HOUSE)).contains(shared);
        assertThat(houses.findSharedWith(guild)).containsExactly(shared);

        guilds.remove(guild);
        assertThat(houses.findSharedWith(guild)).isEmpty();
        assertThat(houses.find(HOUSE)).map(OwnedHouse::share).contains(Optional.empty());
    }

    @Test
    void tellsEachSaleOnce() {
        houses.addSaleNotice(seller, new HouseSale(250_000, "acheteur"));

        assertThat(houses.takeSaleNotices(buyer)).isEmpty();
        assertThat(houses.takeSaleNotices(seller)).containsExactly(new HouseSale(250_000, "acheteur"));
        assertThat(houses.takeSaleNotices(seller)).isEmpty();
    }

    @Test
    void keepsWhatIsInEachChest() {
        houses.save(OwnedHouse.boughtBy(seller, HOUSE));
        HouseChest chest = chests.add(HOUSE, CHEST);
        HouseChest other = chests.add(HOUSE, new MapPosition(1524, 201));
        ItemEffect vitality = ItemEffect.fixed(125, 12);
        Item hat = chests.addItem(chest.id(), new ItemDraft(templates.findById(HAT).orElseThrow(), 3, Optional.empty(),
                List.of(vitality)));
        chests.updateItemQuantity(hat.id(), 2);
        chests.updateKamas(chest.id(), new Kamas(5_000));
        chests.updateCode(chest.id(), CODE);

        assertThat(chests.find(CHEST)).contains(new HouseChest(chest.id(), HOUSE, CHEST, CODE));
        assertThat(chests.findByHouse(HOUSE)).hasSize(2);
        assertThat(chests.loadContent(chest.id()).kamas()).isEqualTo(new Kamas(5_000));
        assertThat(chests.loadContent(chest.id()).items().items()).singleElement().satisfies(stored -> {
            assertThat(stored.quantity()).isEqualTo(2);
            assertThat(stored.effects()).containsExactly(vitality);
        });
        assertThat(chests.loadContent(other.id()).items().items()).isEmpty();

        chests.deleteByHouse(HOUSE);
        assertThat(chests.find(CHEST)).isEmpty();
        assertThat(save.queryForObject("SELECT COUNT(*) FROM house_chest_item_effects", Integer.class)).isZero();
    }
}
