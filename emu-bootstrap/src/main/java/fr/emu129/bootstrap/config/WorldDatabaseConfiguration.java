package fr.emu129.bootstrap.config;

import java.util.Arrays;
import java.util.Map;

import javax.sql.DataSource;

import org.flywaydb.core.Flyway;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.zaxxer.hikari.HikariDataSource;

/**
 * Seconde base, réservée aux données du monde. Volontairement hors des beans DataSource :
 * la base de sauvegarde reste celle que Spring Boot configure tout seul.
 */
@Configuration(proxyBeanMethods = false)
class WorldDatabaseConfiguration {

    private static final String POSTGRESQL_PREFIX = "jdbc:postgresql:";

    /** Empreintes, par version, des migrations réécrites après leur livraison (EMU129-215). */
    private static final Map<String, Integer> FORMER_CHECKSUMS = Map.of("92", -112809587, "108", 1220924486);

    @Bean(destroyMethod = "close")
    WorldDatabase worldDatabase(EmuProperties properties) {
        EmuProperties.Database settings = properties.world().database();
        boolean postgresql = settings.url().startsWith(POSTGRESQL_PREFIX);
        HikariDataSource dataSource = DataSourceBuilder.create()
                .type(HikariDataSource.class)
                .url(settings.url())
                .username(settings.username().isEmpty() ? null : settings.username())
                .password(settings.password().isEmpty() ? null : settings.password())
                .build();
        dataSource.setPoolName("world");
        // SQLite n'accepte qu'un écrivain à la fois.
        dataSource.setMaximumPoolSize(postgresql ? 4 : 1);
        migrate(dataSource);
        return new WorldDatabase(dataSource);
    }

    static void migrate(DataSource dataSource) {
        Flyway flyway = Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/world")
                // Deux chantiers parallèles peuvent livrer leurs migrations dans le désordre.
                .outOfOrder(true)
                .load();
        acceptRewrittenMigrations(flyway);
        flyway.migrate();
    }

    /**
     * Une base SQLite a pu recevoir ces migrations avant leur réécriture pour PostgreSQL. Leur effet est le même :
     * on y note la nouvelle empreinte. Toute autre migration modifiée arrête toujours le démarrage.
     */
    private static void acceptRewrittenMigrations(Flyway flyway) {
        boolean outdated = Arrays.stream(flyway.info().applied())
                .anyMatch(migration -> migration.getVersion() != null && migration.getChecksum() != null
                        && migration.getChecksum().equals(FORMER_CHECKSUMS.get(migration.getVersion().getVersion())));
        if (outdated) {
            flyway.repair();
        }
    }

    /** La base monde et ses outils d'accès. */
    record WorldDatabase(HikariDataSource dataSource, JdbcTemplate jdbc, TransactionTemplate transaction) {

        WorldDatabase(HikariDataSource dataSource) {
            this(dataSource, new JdbcTemplate(dataSource), transactionOn(dataSource));
        }

        private static TransactionTemplate transactionOn(DataSource dataSource) {
            return new TransactionTemplate(new DataSourceTransactionManager(dataSource));
        }

        void close() {
            dataSource.close();
        }
    }
}
