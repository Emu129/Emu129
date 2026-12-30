package fr.emu129.bootstrap.config;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

/** Avec SQLite, les tables communes et celles du serveur restent dans la même base. */
class SaveUpdateTest {

    @TempDir
    private Path directory;

    private SaveLocation save;
    private Flyway template;
    private SaveUpdate update;

    @BeforeEach
    void locateTheSave() {
        save = new SaveLocation("jdbc:sqlite:" + directory.resolve("save.db"), "", "");
        template = Flyway.configure().dataSource(save.url(), "", "").load();
        update = new SaveUpdate(template);
    }

    private void updateBoth() {
        update.updateCommon(save, save, List.of());
        update.updateServer(4007, save, Optional.empty(), save);
    }

    @Test
    void aNewDatabaseHoldsBoth() {
        updateBoth();
        updateBoth();
        SaveSchemas tables = new SaveSchemas(save);
        assertThat(List.of("accounts", "characters", "season_resets")).allMatch(tables::hasTable);
        assertThat(tables.hasTable(SaveTables.FORMER_HISTORY)).isFalse();
    }

    @Test
    void anOlderSaveKeepsItsAccountsAndCharacters() {
        SaveTables.formerMigrations(template, save).target("60").load().migrate();
        JdbcTemplate jdbc = new SaveSchemas(save).jdbc();
        jdbc.update("INSERT INTO accounts (id, username, password_hash, nickname) VALUES (1, 'alice', 'hash', 'Alice')");
        jdbc.update("INSERT INTO characters (account_id, name, breed, gender, level, map_id, cell_id) "
                + "VALUES (1, 'Iopette', 8, 1, 200, 7411, 311)");

        updateBoth();
        updateBoth();

        assertThat(jdbc.queryForList("SELECT nickname FROM accounts", String.class)).containsExactly("Alice");
        assertThat(jdbc.queryForList("SELECT name FROM characters", String.class)).containsExactly("Iopette");
        assertThat(new SaveSchemas(save).hasTable("season_resets")).isTrue();
    }
}
