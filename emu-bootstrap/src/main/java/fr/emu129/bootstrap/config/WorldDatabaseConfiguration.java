package fr.emu129.bootstrap.config;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.flywaydb.core.Flyway;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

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
        if (properties.role().migrates()) {
            migrate(dataSource, properties.gameServersToStop());
        } else {
            SchemaUpdate.awaitDone(migrations(dataSource));
        }
        return new WorldDatabase(dataSource);
    }

    static void migrate(DataSource dataSource, List<GameAddress> gameServers) {
        Flyway flyway = migrations(dataSource);
        acceptRewrittenMigrations(flyway);
        SchemaUpdate.apply(flyway, gameServers);
    }

    private static Flyway migrations(DataSource dataSource) {
        return Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/world")
                // Deux chantiers parallèles peuvent livrer leurs migrations dans le désordre.
                .outOfOrder(true)
                // Retour arrière : la base garde les migrations de la version retirée.
                .ignoreMigrationPatterns("*:future", "*:missing")
                .load();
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
}
