package fr.emu129.bootstrap.config;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import javax.sql.DataSource;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Une sauvegarde remplie avec la version précédente passe la migration V56 sans perdre une ligne, puis accepte des
 * personnages dont le compte vit dans une autre base.
 */
abstract class AccountSeparationMigration {

    /** « ? » : la dernière migration avant V56, quel que soit son numéro. */
    private static final String PREVIOUS_VERSION = "55?";

    private static final List<String> PREVIOUS_SAVE = List.of(
            "INSERT INTO accounts (id, username, password_hash, nickname, bank_kamas) VALUES "
                    + "(1, 'alice', 'hash', 'Alice', 123456789012), (2, 'bob', 'hash', 'Bob', 0)",
            "INSERT INTO remembered_logins (key_hash, account_id, expires_at) VALUES ('key', 1, 99)",
            "INSERT INTO characters (id, account_id, name, breed, gender, level, kamas, map_id, cell_id) VALUES "
                    + "(4, 1, 'Iopette', 8, 1, 200, 5000000, 7411, 311), (5, 2, 'Crapette', 9, 1, 12, 7, 7411, 312)",
            "INSERT INTO character_items (id, character_id, template_id, quantity, position) VALUES "
                    + "(7, 4, 2411, 1, 6), (9, 5, 468, 12, NULL)",
            "INSERT INTO character_item_effects (item_id, position, effect_id, min_value, max_value) VALUES "
                    + "(7, 0, 125, 15, 15)",
            "INSERT INTO bank_items (id, account_id, template_id, quantity) VALUES (3, 1, 468, 100)",
            "INSERT INTO bank_item_effects (item_id, position, effect_id, min_value, max_value) VALUES "
                    + "(3, 0, 110, 5, 5)",
            "INSERT INTO account_contacts (account_id, contact_account_id, kind) VALUES (1, 2, 'FRIEND')",
            "INSERT INTO declined_friend_alerts (account_id) VALUES (2)",
            "INSERT INTO guilds (id, name, name_key, background, background_color, symbol, symbol_color, prospecting, "
                    + "wisdom, pods, tax_collectors) VALUES (6, 'Les Tests', 'les tests', 1, 2, 3, 4, 100, 0, 1000, 1)",
            "INSERT INTO guild_members (character_id, guild_id, rank_id, rights, experience_percent) VALUES "
                    + "(4, 6, 1, 1, 10)",
            "INSERT INTO owned_houses (house_id, account_id, sale_price, code, guild_id) VALUES (68, 1, 0, '12', 6)",
            "INSERT INTO house_chests (id, house_id, map_id, cell_id, kamas) VALUES (2, 68, 1524, 200, 4200)",
            "INSERT INTO house_chest_items (id, chest_id, template_id, quantity) VALUES (1, 2, 468, 30)",
            "INSERT INTO house_sale_notices (account_id, price, buyer_name) VALUES (2, 1000, 'Alice')",
            "INSERT INTO mount_park_sale_notices (account_id, price, guild_name) VALUES (2, 2000, 'Les Tests')",
            "INSERT INTO auction_listings (id, house_map_id, account_id, template_id, quantity, price, expires_at) "
                    + "VALUES (8, 7411, 1, 468, 10, 500, 99)",
            "INSERT INTO auction_notices (account_id, sold, template_id, quantity, price) VALUES (1, 1, 468, 10, 500)");

    private DataSource save;
    private JdbcTemplate jdbc;

    /** Base vide, clés étrangères actives. */
    abstract DataSource emptySave();

    /** Dossier des migrations. */
    abstract String vendor();

    @BeforeEach
    void fillThePreviousVersion() {
        save = emptySave();
        jdbc = new JdbcTemplate(save);
        migrateTo(PREVIOUS_VERSION);
        PREVIOUS_SAVE.forEach(jdbc::update);
    }

    @Test
    void keepsEveryRowOfThePreviousVersion() {
        Map<String, List<Map<String, Object>>> before = contentOf(tables());
        assertThat(before).containsKeys("characters", "bank_items", "owned_houses").doesNotContainKey("bank_kamas");

        migrateTo("latest");

        assertThat(contentOf(List.copyOf(before.keySet()))).isEqualTo(before);
    }

    @Test
    void movesTheKamasOfTheBank() {
        migrateTo("latest");

        assertThat(jdbc.queryForObject("SELECT kamas FROM bank_kamas WHERE account_id = 1", Long.class))
                .isEqualTo(123456789012L);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM bank_kamas", Integer.class)).isOne();
    }

    /** V57 : le serveur de connexion connaît les personnages avant le premier démarrage du jeu. */
    @Test
    void countsTheCharactersOfEachAccount() {
        jdbc.update("INSERT INTO characters (account_id, name, breed, gender, level, map_id, cell_id) "
                + "VALUES (1, 'Seconde', 8, 1, 1, 7411, 311)");
        migrateTo("latest");

        assertThat(jdbc.queryForList("SELECT account_id || ':' || characters FROM character_counts "
                + "WHERE server_id = 4007 ORDER BY account_id", String.class)).containsExactly("1:2", "2:1");
    }

    @Test
    void acceptsAccountsStoredElsewhere() {
        migrateTo("latest");

        List.of("INSERT INTO characters (account_id, name, breed, gender, level, map_id, cell_id) "
                        + "VALUES (99, 'Nomade', 8, 1, 1, 7411, 311)",
                "INSERT INTO account_contacts (account_id, contact_account_id, kind) VALUES (99, 98, 'ENEMY')",
                "INSERT INTO bank_items (account_id, template_id, quantity) VALUES (99, 468, 1)",
                "INSERT INTO bank_kamas (account_id, kamas) VALUES (99, 1)",
                "INSERT INTO declined_friend_alerts (account_id) VALUES (99)",
                "INSERT INTO owned_houses (house_id, account_id) VALUES (69, 99)",
                "INSERT INTO house_sale_notices (account_id, price, buyer_name) VALUES (99, 1, 'Alice')",
                "INSERT INTO mount_park_sale_notices (account_id, price, guild_name) VALUES (99, 1, 'Les Tests')",
                "INSERT INTO auction_listings (house_map_id, account_id, template_id, quantity, price, expires_at) "
                        + "VALUES (7411, 99, 468, 1, 1, 99)",
                "INSERT INTO auction_notices (account_id, sold, template_id, quantity, price) VALUES (99, 0, 468, 1, 0)")
                .forEach(insert -> assertThat(jdbc.update(insert)).as(insert).isOne());
    }

    /** Seuls les liens vers les comptes disparaissent : effacer un compte n'efface plus ses personnages. */
    @Test
    void keepsTheOtherLinks() {
        migrateTo("latest");

        jdbc.update("DELETE FROM characters WHERE id = 4");
        jdbc.update("DELETE FROM accounts WHERE id IN (1, 2)");

        assertThat(jdbc.queryForList("SELECT id FROM character_items", Long.class)).containsExactly(9L);
        assertThat(jdbc.queryForList("SELECT key_hash FROM remembered_logins", String.class)).isEmpty();
        assertThat(jdbc.queryForList("SELECT id FROM characters", Long.class)).containsExactly(5L);
        assertThat(jdbc.queryForList("SELECT account_id FROM owned_houses", Long.class)).containsExactly(1L);
    }

    private void migrateTo(String version) {
        Flyway.configure().dataSource(save).locations("classpath:db/save/" + vendor()).target(version).load()
                .migrate();
    }

    private List<String> tables() {
        return jdbc.queryForList(vendor().equals("sqlite")
                ? "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%'"
                        + " AND name <> 'flyway_schema_history'"
                : "SELECT table_name FROM information_schema.tables WHERE table_schema = current_schema()"
                        + " AND table_name <> 'flyway_schema_history'", String.class);
    }

    private Map<String, List<Map<String, Object>>> contentOf(List<String> tables) {
        Map<String, List<Map<String, Object>>> content = new TreeMap<>();
        tables.forEach(table -> content.put(table, jdbc.queryForList("SELECT * FROM " + table)));
        return content;
    }
}
