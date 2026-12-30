package fr.emu129.infrastructure.persistence;

import java.util.List;

import javax.sql.DataSource;

import org.flywaydb.core.Flyway;

/** Une sauvegarde SQLite neuve : les tables communes et celles d'un serveur de jeu, dans la même base. */
final class TestSave {

    private TestSave() {
    }

    static void create(DataSource dataSource) {
        for (String tables : List.of("common", "server")) {
            Flyway.configure().dataSource(dataSource).locations("classpath:db/" + tables + "/sqlite")
                    .table(tables + "_schema_history").baselineOnMigrate(true).baselineVersion("0").load().migrate();
        }
    }
}
