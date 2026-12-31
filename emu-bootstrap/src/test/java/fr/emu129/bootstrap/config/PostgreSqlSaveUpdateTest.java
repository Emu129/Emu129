package fr.emu129.bootstrap.config;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Une base 1.4.0 remplie, comme en production, passe à un schéma commun et un schéma par serveur sans rien perdre. */
@Tag("e2e")
@EnabledIfEnvironmentVariable(named = PostgreSqlAccountSeparationMigrationTest.SERVER, matches = ".+")
class PostgreSqlSaveUpdateTest {

    private static final String PREFIX = "split_test_";
    private static final int ERATZ = 4007;
    private static final int LITHINIEL = 643;

    /** Ce que la boutique garde sur chaque serveur. */
    private static final List<String> SHOP_TABLES = List.of("character_slots", "character_transfers");

    private static final List<String> ACCOUNTS = List.of(
            "INSERT INTO accounts (username, password_hash, nickname, game_master_level, banned) VALUES "
                    + "('alice', 'hash', 'Alice', 1, FALSE), ('bob', 'hash', 'Bob', 0, TRUE)",
            "INSERT INTO remembered_logins (key_hash, account_id, expires_at) VALUES ('key', 1, 99)",
            "INSERT INTO web_sessions (token_hash, account_id, expires_at) VALUES ('token', 2, 99)",
            "INSERT INTO account_connections (account_id, connected_at, masked_address) VALUES (1, 5, '***.1')",
            "INSERT INTO account_vip (account_id, expires_at) VALUES (2, 4102444800000)",
            "INSERT INTO character_counts (server_id, account_id, characters) VALUES (4007, 1, 1), (643, 1, 1)",
            "INSERT INTO login_banners (image) VALUES ('1')");

    private static final List<String> CHARACTERS = List.of(
            "INSERT INTO characters (account_id, name, breed, gender, level, kamas, map_id, cell_id) VALUES "
                    + "(1, 'Iopette', 8, 1, 200, 5000000000, 7411, 311), (2, 'Crapette', 9, 1, 12, 7, 7411, 312), "
                    + "(2, 'Effacée', 9, 1, 1, 0, 7411, 312)",
            "DELETE FROM characters WHERE id = 3",
            "INSERT INTO character_items (character_id, template_id, quantity, position) VALUES (1, 2411, 1, 6)",
            "INSERT INTO character_item_effects (item_id, position, effect_id, min_value, max_value) VALUES (1, 0, 125, 1, 2)",
            "INSERT INTO bank_kamas (account_id, kamas) VALUES (1, 123456789012)",
            "INSERT INTO account_contacts (account_id, contact_account_id, kind, note) VALUES (1, 2, 'FRIEND', 'é«»')",
            "INSERT INTO guilds (name, name_key, background, background_color, symbol, symbol_color, prospecting, "
                    + "wisdom, pods, tax_collectors) VALUES ('Les Tests', 'les tests', 1, 2, 3, 4, 100, 0, 1000, 1)",
            "INSERT INTO guild_members (character_id, guild_id, rank_id, rights, experience_percent) VALUES (1, 1, 1, 1, 10)",
            "INSERT INTO owned_houses (house_id, account_id, sale_price, code, guild_id) VALUES (68, 1, 0, '12', 1)",
            "INSERT INTO module_data (character_id, module, name, value) VALUES (1, 'parchomancy', 'floor', '2')",
            "DELETE FROM chat_commands");

    private final SaveLocation database = new SaveLocation(
            System.getenv(PostgreSqlAccountSeparationMigrationTest.SERVER) + "/emu129", "emu129", "emu129");
    private final SaveLocation main = schema("main");
    private final SaveLocation common = schema("common");
    private final SaveLocation eratz = schema("eratz");
    private final SaveLocation lithiniel = schema("lithiniel");
    private final SaveLocation season = schema("lithiniel_140");
    private final Flyway template = Flyway.configure().dataSource(database.url(), "emu129", "emu129").load();
    private final SaveUpdate update = new SaveUpdate(template);

    @BeforeEach
    @AfterEach
    void dropSchemas() {
        JdbcTemplate jdbc = new SaveSchemas(database).jdbc();
        jdbc.queryForList("SELECT schema_name FROM information_schema.schemata WHERE schema_name LIKE 'split_test_%'",
                String.class).forEach(schema -> jdbc.execute("DROP SCHEMA " + schema + " CASCADE"));
    }

    private SaveLocation schema(String name) {
        return database.inSchema(PREFIX + name);
    }

    private void fillVersion140() {
        for (SaveLocation save : List.of(main, season, lithiniel)) {
            SaveTables.formerMigrations(template, save).load().migrate();
            CHARACTERS.forEach(jdbc(save)::update);
        }
        ACCOUNTS.forEach(jdbc(main)::update);
        jdbc(season).update("UPDATE characters SET name = 'Rawz-Eca' WHERE id = 1");
        jdbc(lithiniel).update("UPDATE characters SET name = 'Saison-Passee' WHERE id = 1");
    }

    private void updateAll() {
        update.updateCommon(common, main, List.of());
        update.updateServer(ERATZ, eratz, Optional.of(main), common);
        update.updateServer(LITHINIEL, lithiniel, Optional.of(season), common);
    }

    @Test
    void everythingReachesItsSchemaAndTheOldOnesStayAsTheyWere() {
        fillVersion140();
        Map<String, Object> mainBefore = contentOf(main);
        Map<String, Object> seasonBefore = contentOf(season);
        Map<String, Object> pastBefore = contentOf(lithiniel);

        updateAll();

        assertThat(contentOf(main)).isEqualTo(mainBefore);
        assertThat(contentOf(season)).isEqualTo(seasonBefore);
        assertThat(contentOf(database.inSchema(archiveOf(lithiniel)))).isEqualTo(pastBefore);

        Map<String, Object> accounts = contentOf(common);
        accounts.keySet().removeAll(List.of("season_resets", SaveTables.COMMON.history()));
        Map<String, Object> characters = contentOf(eratz);
        characters.remove(SaveTables.SERVER.history());
        removeWhatWasBornLater(accounts);
        removeWhatWasBornLater(characters);
        assertThat(accounts).hasSize(8);
        assertThat(accounts.keySet()).doesNotContainAnyElementsOf(characters.keySet());
        Map<String, Object> together = new TreeMap<>(accounts);
        together.putAll(characters);
        mainBefore.remove(SaveTables.FORMER_HISTORY);
        // Cette colonne n'était plus lue depuis V56.
        mainBefore.put("accounts", jdbc(main).queryForList("SELECT * FROM accounts").stream()
                .peek(row -> row.remove("bank_kamas")).map(Object::toString).sorted().toList());
        assertThat(together).isEqualTo(mainBefore);

        Map<String, Object> newSeason = contentOf(lithiniel);
        removeWhatWasBornLater(newSeason);
        newSeason.forEach((table, rows) -> {
            if (!table.equals(SaveTables.SERVER.history())) {
                assertThat(rows).as(table).isEqualTo(seasonBefore.get(table));
            }
        });
    }

    /** Ni les bots, ni les ogrines, ni leur boutique n'existaient en 1.4.0 : leurs tables naissent vides. */
    private static void removeWhatWasBornLater(Map<String, Object> content) {
        content.entrySet().removeIf(table -> {
            boolean born = table.getKey().startsWith("bot_") || table.getKey().startsWith("ogrine_")
                    || SHOP_TABLES.contains(table.getKey());
            if (born) {
                assertThat(table.getValue()).as(table.getKey()).isEqualTo(List.of());
            }
            return born;
        });
        // Personne n'avait encore de personnage gardé après sa suppression.
        content.computeIfPresent("characters", (table, rows) -> ((List<?>) rows).stream()
                .map(row -> row.toString().replace(", deleted_at=null", "")).toList());
    }

    @Test
    void anIdentifierIsNeverGivenTwice() {
        fillVersion140();
        updateAll();
        assertThat(jdbc(eratz).queryForObject("INSERT INTO characters (account_id, name, breed, gender, level, map_id, "
                + "cell_id) VALUES (1, 'Nouvelle', 8, 1, 1, 7411, 311) RETURNING id", Long.class)).isEqualTo(4);
        assertThat(jdbc(common).queryForObject("INSERT INTO accounts (username, password_hash, nickname) "
                + "VALUES ('carol', 'hash', 'Carol') RETURNING id", Long.class)).isEqualTo(3);
    }

    @Test
    void theCopyIsMadeOnce() {
        fillVersion140();
        updateAll();
        jdbc(eratz).update("DELETE FROM characters WHERE id = 1");
        jdbc(common).update("UPDATE accounts SET nickname = 'Alizée' WHERE id = 1");
        Map<String, Object> played = contentOf(eratz);

        updateAll();

        assertThat(contentOf(eratz)).isEqualTo(played);
        assertThat(jdbc(common).queryForObject("SELECT nickname FROM accounts WHERE id = 1", String.class))
                .isEqualTo("Alizée");
    }

    @Test
    void anInterruptedCopyStartsAgain() {
        fillVersion140();
        update.updateCommon(common, main, List.of());
        String draft = PREFIX + "eratz_copy";
        jdbc(database).execute("CREATE SCHEMA " + draft);
        jdbc(database).execute("CREATE TABLE " + draft + ".characters (id INT)");
        assertThatThrownBy(() -> update.updateServer(ERATZ, eratz, Optional.of(main), common))
                .as("a schema that is not ours").hasMessageContaining(draft);

        jdbc(database).execute("COMMENT ON SCHEMA " + draft + " IS 'Copy in progress (EMU129-408)'");
        update.updateServer(ERATZ, eratz, Optional.of(main), common);

        assertThat(namesIn(eratz)).containsExactly("Iopette", "Crapette");
        assertThat(new SaveSchemas(database).exists(draft)).isFalse();
    }

    @Test
    void withoutASchemaOfItsOwnAServerKeepsItsCharactersInPlace() {
        fillVersion140();
        update.updateCommon(common, main, List.of());
        update.updateServer(ERATZ, main, Optional.empty(), common);
        assertThat(namesIn(main)).containsExactly("Iopette", "Crapette");
        update.updateServer(ERATZ, main, Optional.empty(), common);

        // Régler son schéma plus tard reprend tout de même ses personnages.
        update.updateServer(ERATZ, eratz, Optional.of(main), common);
        assertThat(namesIn(eratz)).containsExactly("Iopette", "Crapette");
    }

    @Test
    void aWrongSchemaNeverOpensAnEmptyServer() {
        fillVersion140();
        update.updateCommon(common, main, List.of());
        assertThatThrownBy(() -> update.updateServer(ERATZ, eratz, Optional.empty(), common))
                .hasMessageContaining("Server 4007 would open empty").hasMessageContaining("1 accounts");
        assertThat(new SaveSchemas(database).exists(eratz.schema())).isFalse();
    }

    @Test
    void aNewDatabaseStartsWithTheTablesOfEachOne() {
        update.updateCommon(common, main, List.of());
        update.updateServer(ERATZ, eratz, Optional.of(main), common);
        assertThat(jdbc(common).queryForObject("SELECT COUNT(*) FROM login_news", Integer.class)).isOne();
        assertThat(new SaveSchemas(common).hasTable("characters")).isFalse();
        assertThat(new SaveSchemas(eratz).hasTable("accounts")).isFalse();
        assertThat(namesIn(eratz)).isEmpty();
    }

    @Test
    void aNewSeasonArchivesTheSaveOfItsServerOnly() {
        fillVersion140();
        updateAll();
        Map<String, Object> played = contentOf(lithiniel);
        jdbc(database).execute("DROP SCHEMA " + archiveOf(lithiniel) + " CASCADE");
        jdbc(common).update("INSERT INTO season_resets (server_id) VALUES (643)");

        updateAll();

        assertThat(namesIn(eratz)).containsExactly("Iopette", "Crapette");
        assertThat(contentOf(database.inSchema(archiveOf(lithiniel)))).isEqualTo(played);
        assertThat(jdbc(common).queryForList("SELECT server_id FROM character_counts", Integer.class))
                .containsExactly(ERATZ);
        assertThat(jdbc(common).queryForObject("SELECT COUNT(*) FROM season_resets", Integer.class)).isZero();
        assertThat(namesIn(lithiniel)).as("the first copy does not come back").isEmpty();
    }

    @Test
    void aGameServerWaitsForThePreviousOneToLeaveItsSchema() throws Exception {
        try (SaveLock next = new SaveLock(); SaveLock neighbour = new SaveLock()) {
            CompletableFuture<Void> waiting;
            try (SaveLock previous = new SaveLock()) {
                previous.acquire(eratz);
                neighbour.acquire(lithiniel);
                waiting = CompletableFuture.runAsync(() -> next.acquire(eratz));
                Thread.sleep(1500);
                assertThat(waiting).isNotDone();
            }
            waiting.get(20, TimeUnit.SECONDS);
        }
    }

    private String archiveOf(SaveLocation save) {
        return jdbc(database).queryForObject("SELECT schema_name FROM information_schema.schemata "
                + "WHERE schema_name LIKE ?", String.class, save.schema() + "_archive_%");
    }

    private static List<String> namesIn(SaveLocation save) {
        return jdbc(save).queryForList("SELECT name FROM characters ORDER BY id", String.class);
    }

    private static JdbcTemplate jdbc(SaveLocation save) {
        return new SaveSchemas(save).jdbc();
    }

    private static Map<String, Object> contentOf(SaveLocation save) {
        Map<String, Object> content = new TreeMap<>();
        for (String table : new SaveSchemas(save).tables(save.schema())) {
            content.put(table, jdbc(save).queryForList("SELECT * FROM " + table).stream()
                    .map(Object::toString).sorted().toList());
        }
        return content;
    }
}
