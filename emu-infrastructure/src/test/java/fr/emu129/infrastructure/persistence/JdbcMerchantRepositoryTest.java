package fr.emu129.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.Clock;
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
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.merchant.MerchantStand;
import fr.emu129.domain.merchant.Shop;
import fr.emu129.domain.merchant.ShopItem;
import fr.emu129.domain.world.Orientation;

/** Magasins et étals des marchands dans une vraie sauvegarde SQLite. */
class JdbcMerchantRepositoryTest {

    private static final int BREAD = 468;
    private static final int HAT = 2411;
    private static final MapPosition MARKET = new MapPosition(7411, 311);

    @TempDir
    static Path worldDirectory;

    @TempDir
    Path saveDirectory;

    private static JdbcItemTemplateRepository templates;
    private JdbcMerchantRepository merchants;
    private JdbcCharacterRepository characters;
    private AccountId account;
    private CharacterId owner;
    private CharacterId other;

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
        JdbcClient jdbc = JdbcClient.create(dataSource);
        merchants = new JdbcMerchantRepository(jdbc, templates, Clock.systemUTC());
        characters = new JdbcCharacterRepository(jdbc);
        account = new JdbcAccountRepository(jdbc).add(new AccountDraft(new Username("vendeur"),
                new PasswordHash("hash"), "Vendeur", new SecretChallenge("Qui ?", "moi"), 0)).id();
        owner = character("Marchand");
        other = character("Voisin");
    }

    private CharacterId character(String name) {
        return characters.add(new CharacterDraft(account, new CharacterName(name), Breed.IOP, Gender.MALE,
                new Level(20), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO, MARKET)).id();
    }

    private static ItemDraft draft(int templateId, int quantity, ItemEffect... effects) {
        ItemTemplate template = templates.findById(templateId).orElseThrow();
        return new ItemDraft(template, quantity, Optional.empty(), List.of(effects));
    }

    @Test
    void keepsTheShopOfEachCharacter() {
        ShopItem bread = merchants.add(owner, draft(BREAD, 10), 30);
        ShopItem hat = merchants.add(owner, draft(HAT, 1, ItemEffect.fixed(125, 12)), 5_000_000_000L / 10);
        merchants.add(other, draft(BREAD, 1), 1);

        assertThat(merchants.shopOf(owner).items()).containsExactly(bread, hat);
        merchants.update(bread.item().id(), 4, 35);
        assertThat(merchants.shopOf(owner).find(bread.item().id())).hasValueSatisfying(found -> {
            assertThat(found.item().quantity()).isEqualTo(4);
            assertThat(found.unitPrice()).isEqualTo(35);
        });
        merchants.remove(hat.item().id());
        assertThat(merchants.shopOf(owner).items()).hasSize(1);
        assertThat(merchants.shopOf(other).items()).hasSize(1);
    }

    @Test
    void keepsTheStandsOfAMap() {
        MerchantStand stand = new MerchantStand(owner, MARKET, Orientation.SOUTH_WEST);
        assertThat(merchants.standOf(owner)).isEmpty();
        merchants.openStand(stand);
        assertThat(merchants.standOf(owner)).contains(stand);
        assertThat(merchants.standsOn(MARKET.mapId())).containsExactly(stand);
        assertThat(merchants.standsOn(1)).isEmpty();
        merchants.closeStand(owner);
        assertThat(merchants.standsOn(MARKET.mapId())).isEmpty();
    }

    @Test
    void earningsAreTakenOnce() {
        merchants.addEarnings(owner, 200);
        merchants.addEarnings(owner, 50);
        assertThat(merchants.takeEarnings(other)).isZero();
        assertThat(merchants.takeEarnings(owner)).isEqualTo(250);
        assertThat(merchants.takeEarnings(owner)).isZero();
    }

    @Test
    void aDeletedCharacterLeavesNothingBehind() {
        merchants.add(owner, draft(HAT, 1, ItemEffect.fixed(125, 12)), 10);
        merchants.openStand(new MerchantStand(owner, MARKET, Orientation.SOUTH_WEST));
        characters.remove(owner);
        assertThat(merchants.shopOf(owner)).isEqualTo(new Shop(List.of()));
        assertThat(merchants.standsOn(MARKET.mapId())).isEmpty();
    }
}
