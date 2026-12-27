package fr.emu129.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.Instant;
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
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.guild.GuildEmblem;
import fr.emu129.domain.guild.GuildId;
import fr.emu129.domain.guild.GuildName;
import fr.emu129.domain.guild.TaxCollector;
import fr.emu129.domain.guild.TaxCollectorName;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemTemplate;

/** Les percepteurs et leur récolte dans une vraie sauvegarde SQLite. */
class JdbcTaxCollectorRepositoryTest {

    private static final int BREAD = 468;
    private static final MapPosition FIELD = new MapPosition(7411, 311);

    @TempDir
    static Path worldDirectory;

    @TempDir
    Path saveDirectory;

    private static JdbcItemTemplateRepository templates;
    private JdbcTaxCollectorRepository collectors;
    private JdbcGuildRepository guilds;
    private PlayerCharacter owner;
    private GuildId guild;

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
        collectors = new JdbcTaxCollectorRepository(jdbc, templates);
        guilds = new JdbcGuildRepository(jdbc);
        AccountId account = new JdbcAccountRepository(jdbc).add(new AccountDraft(new Username("meneur"),
                new PasswordHash("hash"), "Meneur", new SecretChallenge("Qui ?", "moi"), 0)).id();
        owner = new JdbcCharacterRepository(jdbc).add(new CharacterDraft(account, new CharacterName("Meneur"),
                Breed.IOP, Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO, FIELD));
        guild = guilds.add(new GuildName("Les Bouftous"), new GuildEmblem(9, 255, 36, 0)).id();
    }

    private TaxCollector add(MapPosition position) {
        return collectors.add(guild, new TaxCollectorName(60, 193), owner, position, Instant.ofEpochMilli(5));
    }

    @Test
    void storesCollectorsAndWhatTheyGained() {
        TaxCollector hired = add(FIELD);
        TaxCollector second = add(new MapPosition(7412, 200));

        assertThat(hired).isEqualTo(new TaxCollector(hired.id(), guild, new TaxCollectorName(60, 193), owner.id(),
                "Meneur", FIELD, Instant.ofEpochMilli(5), 0, 0));
        assertThat(collectors.onMap(FIELD.mapId())).contains(hired);
        assertThat(collectors.ofGuild(guild)).containsExactly(hired, second);

        collectors.updateGains(hired.id(), 5_000_000_000L, 30);
        assertThat(collectors.find(hired.id()).orElseThrow().experience()).isEqualTo(5_000_000_000L);
        assertThat(collectors.find(hired.id()).orElseThrow().kamas()).isEqualTo(30);

        collectors.remove(hired.id());
        assertThat(collectors.find(hired.id())).isEmpty();
        guilds.remove(guild);
        assertThat(collectors.find(second.id())).as("a disbanded guild loses its collectors").isEmpty();
    }

    @Test
    void storesItemsWithTheirEffects() {
        TaxCollector hired = add(FIELD);
        ItemTemplate bread = templates.findById(BREAD).orElseThrow();
        List<ItemEffect> effects = List.of(new ItemEffect(125, 10, 10));
        Item item = collectors.addItem(hired.id(), new ItemDraft(bread, 5, Optional.empty(), effects));

        collectors.updateItemQuantity(item.id(), 3);
        assertThat(collectors.itemsOf(hired.id()).items()).singleElement().satisfies(stored -> {
            assertThat(stored.id()).isEqualTo(item.id());
            assertThat(stored.quantity()).isEqualTo(3);
            assertThat(stored.effects()).isEqualTo(effects);
        });
        collectors.removeItem(item.id());
        assertThat(collectors.itemsOf(hired.id()).items()).isEmpty();
    }

    @Test
    void remembersHowLongAMapRests() {
        assertThat(collectors.restEndOn(FIELD.mapId())).isEmpty();
        collectors.restOn(FIELD.mapId(), Instant.ofEpochMilli(5));
        collectors.restOn(FIELD.mapId(), Instant.ofEpochMilli(9));
        assertThat(collectors.restEndOn(FIELD.mapId())).contains(Instant.ofEpochMilli(9));
    }
}
