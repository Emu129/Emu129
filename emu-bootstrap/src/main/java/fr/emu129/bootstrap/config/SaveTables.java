package fr.emu129.bootstrap.config;

import java.util.Locale;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.configuration.FluentConfiguration;

/** Les deux familles de tables d'une sauvegarde. Chacune a ses migrations et son historique (EMU129-408). */
enum SaveTables {

    /** Les comptes et l'écran de connexion, communs à tous les serveurs de jeu. */
    COMMON("accounts"),
    /** Les personnages et tout ce qui est propre à un serveur de jeu. */
    SERVER("characters");

    /** Historique d'avant EMU129-408, quand une même suite de migrations créait les deux familles. */
    static final String FORMER_HISTORY = "flyway_schema_history";
    /** Première migration de chaque famille : les mêmes tables que l'ancienne suite, une fois finie. */
    static final String FIRST_VERSION = "1";

    private final String mainTable;

    SaveTables(String mainTable) {
        this.mainTable = mainTable;
    }

    String history() {
        return name().toLowerCase(Locale.ROOT) + "_schema_history";
    }

    /** Présente dès que la famille existe, quelle que soit la version. */
    String mainTable() {
        return mainTable;
    }

    /** @param template réglages communs : ordre libre, migrations d'une version retirée… */
    FluentConfiguration migrations(Flyway template, SaveLocation location) {
        return configure(template, location, name().toLowerCase(Locale.ROOT))
                .table(history())
                // Sans schémas (SQLite), les deux familles partagent la même base : la seconde ne la trouve pas vide.
                .baselineOnMigrate(true).baselineVersion("0");
    }

    /** L'ancienne suite, qui ne reçoit plus de migration. */
    static FluentConfiguration formerMigrations(Flyway template, SaveLocation location) {
        return configure(template, location, "save").table(FORMER_HISTORY);
    }

    private static FluentConfiguration configure(Flyway template, SaveLocation location, String folder) {
        FluentConfiguration configuration = Flyway.configure().configuration(template.getConfiguration())
                .dataSource(location.url(), location.username(), location.password())
                .locations("classpath:db/" + folder + "/" + (location.isPostgreSql() ? "postgresql" : "sqlite"));
        return location.schema().isEmpty() ? configuration : configuration.schemas(location.schema());
    }
}
