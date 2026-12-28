package fr.emu129.bootstrap.config;

import javax.sql.DataSource;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** La même migration sur PostgreSQL, comme en production, dans un schéma jetable de la base des tests. */
@Tag("e2e")
@EnabledIfEnvironmentVariable(named = PostgreSqlAccountSeparationMigrationTest.SERVER, matches = ".+")
class PostgreSqlAccountSeparationMigrationTest extends AccountSeparationMigration {

    static final String SERVER = "EMU_TEST_POSTGRESQL_URL";
    private static final String SCHEMA = "account_separation_migration";

    @Override
    DataSource emptySave() {
        execute("DROP SCHEMA IF EXISTS " + SCHEMA + " CASCADE");
        execute("CREATE SCHEMA " + SCHEMA);
        return database("?currentSchema=" + SCHEMA);
    }

    @AfterEach
    void dropSchema() {
        execute("DROP SCHEMA " + SCHEMA + " CASCADE");
    }

    @Override
    String vendor() {
        return "postgresql";
    }

    private static void execute(String sql) {
        new JdbcTemplate(database("")).execute(sql);
    }

    private static DataSource database(String options) {
        return new DriverManagerDataSource(System.getenv(SERVER) + "/emu129" + options, "emu129", "emu129");
    }
}
