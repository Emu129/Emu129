package fr.emu129.bootstrap.config;

import java.util.Optional;

import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.simple.JdbcClient;

import com.zaxxer.hikari.HikariDataSource;

/**
 * Base des comptes, commune à tous les serveurs de jeu. Par défaut c'est la sauvegarde elle-même, par la même
 * source de données : SQLite n'accepte qu'un écrivain à la fois. Un autre serveur de jeu y accède par
 * {@code emu.login.database} et garde ses personnages dans sa propre sauvegarde.
 */
@Configuration(proxyBeanMethods = false)
class LoginDatabaseConfiguration {

    private static final String POSTGRESQL_PREFIX = "jdbc:postgresql:";

    @Bean(destroyMethod = "close")
    LoginDatabase loginDatabase(EmuProperties properties, JdbcClient save) {
        EmuProperties.LoginDatabase settings = properties.login().database();
        return settings.url().isBlank() ? new LoginDatabase(save, Optional.empty()) : connect(settings);
    }

    /** Les migrations de cette base restent à la charge du serveur dont elle est la sauvegarde. */
    private static LoginDatabase connect(EmuProperties.LoginDatabase settings) {
        HikariDataSource dataSource = DataSourceBuilder.create()
                .type(HikariDataSource.class)
                .url(settings.url())
                .username(settings.username().isEmpty() ? null : settings.username())
                .password(settings.password().isEmpty() ? null : settings.password())
                .build();
        dataSource.setPoolName("login");
        dataSource.setMaximumPoolSize(settings.url().startsWith(POSTGRESQL_PREFIX) ? 4 : 1);
        return new LoginDatabase(JdbcClient.create(dataSource), Optional.of(dataSource));
    }

    /** @param ownPool connexions réservées aux comptes, quand ils ont leur propre base */
    record LoginDatabase(JdbcClient jdbc, Optional<HikariDataSource> ownPool) {

        void close() {
            ownPool.ifPresent(HikariDataSource::close);
        }
    }
}
