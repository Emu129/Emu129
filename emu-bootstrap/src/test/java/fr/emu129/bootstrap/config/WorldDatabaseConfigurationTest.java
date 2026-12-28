package fr.emu129.bootstrap.config;

import java.nio.file.Path;
import java.util.List;

import org.flywaydb.core.api.exception.FlywayValidateException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;
import org.sqlite.SQLiteDataSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WorldDatabaseConfigurationTest {

    private final SQLiteDataSource world = new SQLiteDataSource();
    private final JdbcTemplate jdbc = new JdbcTemplate(world);

    @BeforeEach
    void createWorld(@TempDir Path directory) {
        world.setUrl("jdbc:sqlite:" + directory.resolve("world.db"));
        WorldDatabaseConfiguration.migrate(world, List.of());
    }

    @Test
    void aWorldThatReceivedMigrationsBeforeTheirRewriteStillStarts() {
        int current = checksum("92");
        jdbc.update("UPDATE flyway_schema_history SET checksum = -112809587 WHERE version = '92'");
        jdbc.update("UPDATE flyway_schema_history SET checksum = 1220924486 WHERE version = '108'");

        WorldDatabaseConfiguration.migrate(world, List.of());

        assertThat(checksum("92")).isEqualTo(current);
    }

    @Test
    void anyOtherChangedMigrationStopsTheServer() {
        jdbc.update("UPDATE flyway_schema_history SET checksum = 1 WHERE version = '91'");

        assertThatThrownBy(() -> WorldDatabaseConfiguration.migrate(world, List.of()))
                .isInstanceOf(FlywayValidateException.class);
    }

    private int checksum(String version) {
        return jdbc.queryForObject("SELECT checksum FROM flyway_schema_history WHERE version = ?", Integer.class,
                version);
    }
}
