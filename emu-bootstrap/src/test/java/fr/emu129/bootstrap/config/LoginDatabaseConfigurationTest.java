package fr.emu129.bootstrap.config;

import java.nio.file.Path;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.sqlite.SQLiteDataSource;

import fr.emu129.application.port.out.UnitOfWork;
import fr.emu129.domain.account.AccountDraft;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.PasswordHash;
import fr.emu129.domain.account.SecretChallenge;
import fr.emu129.domain.account.Username;
import fr.emu129.infrastructure.persistence.JdbcAccountRepository;

import static org.assertj.core.api.Assertions.assertThat;

class LoginDatabaseConfigurationTest {

    @EnableConfigurationProperties(EmuProperties.class)
    static class Settings {
    }

    @TempDir
    private Path directory;

    private JdbcClient save;
    private ApplicationContextRunner server;

    @BeforeEach
    void createSave() {
        save = JdbcClient.create(migrated("save.db"));
        server = new ApplicationContextRunner()
                .withUserConfiguration(Settings.class, LoginDatabaseConfiguration.class)
                .withBean(JdbcClient.class, () -> save)
                .withBean(UnitOfWork.class, () -> Runnable::run);
    }

    @Test
    void accountsLiveInTheSaveByDefault() {
        server.run(context -> assertThat(context.getBean(LoginDatabase.class).jdbc()).isSameAs(save));
    }

    @Test
    void anotherGameServerReadsTheAccountsOfTheLoginDatabase() {
        JdbcAccountRepository shared = new JdbcAccountRepository(JdbcClient.create(migrated("login.db")));
        AccountId alice = shared.add(new AccountDraft(new Username("alice"), new PasswordHash("hash"), "Alice",
                new SecretChallenge("", ""), 0)).id();

        server.withPropertyValues("emu.login.database.url=" + url("login.db")).run(context -> {
            JdbcAccountRepository accounts = new JdbcAccountRepository(context.getBean(LoginDatabase.class).jdbc());
            assertThat(accounts.findById(alice)).hasValueSatisfying(
                    account -> assertThat(account.nickname()).isEqualTo("Alice"));
        });
        assertThat(new JdbcAccountRepository(save).count()).isZero();
    }

    private SQLiteDataSource migrated(String file) {
        SQLiteDataSource dataSource = new SQLiteDataSource();
        dataSource.setUrl(url(file));
        Flyway.configure().dataSource(dataSource).locations("classpath:db/common/sqlite").load().migrate();
        return dataSource;
    }

    private String url(String file) {
        return "jdbc:sqlite:" + directory.resolve(file);
    }
}
