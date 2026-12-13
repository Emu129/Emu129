package fr.emu129.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;

import fr.emu129.domain.account.Account;
import fr.emu129.domain.account.AccountDraft;
import fr.emu129.domain.account.PasswordHash;
import fr.emu129.domain.account.SecretChallenge;
import fr.emu129.domain.account.Username;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Color;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;

/** Vérifie les requêtes et les migrations sur une vraie base SQLite. */
class JdbcRepositoriesTest {

    @TempDir
    Path directory;

    private JdbcAccountRepository accounts;
    private JdbcCharacterRepository characters;

    @BeforeEach
    void migrateDatabase() {
        SQLiteConfig config = new SQLiteConfig();
        config.enforceForeignKeys(true);
        SQLiteDataSource dataSource = new SQLiteDataSource(config);
        dataSource.setUrl("jdbc:sqlite:" + directory.resolve("test.db"));
        Flyway.configure().dataSource(dataSource).locations("classpath:db/migration/sqlite").load().migrate();
        JdbcClient jdbc = JdbcClient.create(dataSource);
        accounts = new JdbcAccountRepository(jdbc);
        characters = new JdbcCharacterRepository(jdbc);
    }

    private Account anAccount() {
        return accounts.add(new AccountDraft(new Username("admin"), new PasswordHash("hash"), "Admin",
                new SecretChallenge("Q ?", "A"), 0));
    }

    private CharacterDraft aCharacter(Account owner, String name) {
        return new CharacterDraft(owner.id(), new CharacterName(name), Breed.SADIDA, Gender.FEMALE, new Level(12),
                new Progress(1234, 55, 11),
                new Colors(Color.of(0x123456), Color.DEFAULT, Color.of(0)), new Kamas(99), new MapPosition(7411, 311));
    }

    @Test
    void storesAndReadsAccounts() {
        Account created = anAccount();
        assertThat(accounts.count()).isEqualTo(1);
        assertThat(accounts.findByUsername(new Username("ADMIN"))).contains(created);
        assertThat(accounts.findById(created.id())).contains(created);
    }

    @Test
    void storesReadsAndRemovesCharacters() {
        Account owner = anAccount();
        PlayerCharacter created = characters.add(aCharacter(owner, "Sadi"));

        assertThat(characters.findById(created.id())).contains(created);
        assertThat(characters.findByAccount(owner.id())).containsExactly(created);
        assertThat(characters.countByAccount(owner.id())).isEqualTo(1);
        assertThat(characters.existsByName(new CharacterName("SADI"))).isTrue();

        characters.updatePosition(created.id(), new MapPosition(7412, 36));
        assertThat(characters.findById(created.id()).orElseThrow().position()).isEqualTo(new MapPosition(7412, 36));

        characters.remove(created.id());
        assertThat(characters.findById(created.id())).isEmpty();
    }
}
