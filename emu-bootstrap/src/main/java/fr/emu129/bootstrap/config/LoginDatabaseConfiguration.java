package fr.emu129.bootstrap.config;

import java.util.Optional;

import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import fr.emu129.application.port.out.UnitOfWork;
import fr.emu129.infrastructure.persistence.TransactionalUnitOfWork;

import com.zaxxer.hikari.HikariDataSource;

/**
 * Tables communes à tous les serveurs de jeu : le schéma {@code common} de PostgreSQL. Avec SQLite, elles sont dans la
 * sauvegarde elle-même, lue par la même source de données : il n'accepte qu'un écrivain à la fois.
 */
@Configuration(proxyBeanMethods = false)
class LoginDatabaseConfiguration {

    @Bean(destroyMethod = "close")
    LoginDatabase loginDatabase(EmuProperties properties, Environment environment, JdbcClient save,
                                UnitOfWork saveUnitOfWork) {
        SaveLocation own = SaveLocation.main(environment);
        EmuProperties.LoginDatabase settings = properties.login().database();
        SaveLocation common = SaveLocation.accounts(settings, own).common(settings.schema());
        return common.isSameAs(own)
                ? new LoginDatabase(save, saveUnitOfWork, Optional.empty())
                : connect(common);
    }

    private static LoginDatabase connect(SaveLocation settings) {
        HikariDataSource dataSource = DataSourceBuilder.create()
                .type(HikariDataSource.class)
                .url(settings.url())
                .username(settings.username().isEmpty() ? null : settings.username())
                .password(settings.password().isEmpty() ? null : settings.password())
                .build();
        dataSource.setPoolName("login");
        dataSource.setMaximumPoolSize(settings.isPostgreSql() ? 4 : 1);
        return new LoginDatabase(JdbcClient.create(dataSource),
                new TransactionalUnitOfWork(new TransactionTemplate(new JdbcTransactionManager(dataSource))),
                Optional.of(dataSource));
    }
}
