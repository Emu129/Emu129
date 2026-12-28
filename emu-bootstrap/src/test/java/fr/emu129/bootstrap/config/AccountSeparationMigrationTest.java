package fr.emu129.bootstrap.config;

import java.nio.file.Path;

import javax.sql.DataSource;

import org.junit.jupiter.api.io.TempDir;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;

/** La migration qui sépare les comptes du jeu, sur SQLite. */
class AccountSeparationMigrationTest extends AccountSeparationMigration {

    @TempDir
    private Path directory;

    @Override
    DataSource emptySave() {
        SQLiteConfig config = new SQLiteConfig();
        config.enforceForeignKeys(true);
        SQLiteDataSource dataSource = new SQLiteDataSource(config);
        dataSource.setUrl("jdbc:sqlite:" + directory.resolve("save.db"));
        return dataSource;
    }

    @Override
    String vendor() {
        return "sqlite";
    }
}
