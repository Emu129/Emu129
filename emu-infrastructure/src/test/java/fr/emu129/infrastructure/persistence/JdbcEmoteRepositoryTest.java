package fr.emu129.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;

import javax.sql.DataSource;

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
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;

/** Attitudes apprises, dans la sauvegarde SQLite. */
class JdbcEmoteRepositoryTest {

    @TempDir
    Path directory;

    private JdbcEmoteRepository emotes;
    private PlayerCharacter owner;

    @BeforeEach
    void migrateSave() {
        SQLiteConfig config = new SQLiteConfig();
        config.enforceForeignKeys(true);
        SQLiteDataSource dataSource = new SQLiteDataSource(config);
        dataSource.setUrl("jdbc:sqlite:" + directory.resolve("save.db"));
        Flyway.configure().dataSource((DataSource) dataSource).locations("classpath:db/save/sqlite").load()
                .migrate();
        JdbcClient save = JdbcClient.create(dataSource);
        emotes = new JdbcEmoteRepository(save);
        owner = veteran(save);
    }

    @Test
    void everyCharacterLearnsItsOwnEmotes() {
        assertThat(emotes.learned(owner.id())).as("a new character").isEmpty();
        assertThat(emotes.learn(owner.id(), 19)).isTrue();
        assertThat(emotes.learn(owner.id(), 19)).isFalse();
        assertThat(emotes.learn(owner.id(), 2)).isTrue();
        assertThat(emotes.learned(owner.id())).containsExactlyInAnyOrder(2, 19);
    }

    @Test
    void charactersFromBeforeKeepTheirTwentyEmotes() {
        SQLiteDataSource old = new SQLiteDataSource(new SQLiteConfig());
        old.setUrl("jdbc:sqlite:" + directory.resolve("old.db"));
        migrate(old, "39");
        JdbcClient save = JdbcClient.create(old);
        PlayerCharacter veteran = veteran(save);
        migrate(old, "latest");
        assertThat(new JdbcEmoteRepository(save).learned(veteran.id())).hasSize(19).contains(2, 22, 23)
                .doesNotContain(1, 17);
    }

    private static void migrate(DataSource save, String version) {
        Flyway.configure().dataSource(save).locations("classpath:db/save/sqlite").target(version).load().migrate();
    }

    private static PlayerCharacter veteran(JdbcClient save) {
        Account account = new JdbcAccountRepository(save).add(new AccountDraft(new Username("admin"),
                new PasswordHash("hash"), "Admin", new SecretChallenge("Q ?", "A"), 0));
        return new JdbcCharacterRepository(save).add(new CharacterDraft(account.id(), new CharacterName("Vampyre"),
                Breed.IOP, Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(7411, 311)));
    }
}
