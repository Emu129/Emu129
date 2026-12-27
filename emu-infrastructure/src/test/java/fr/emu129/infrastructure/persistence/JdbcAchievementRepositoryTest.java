package fr.emu129.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;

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
import fr.emu129.domain.achievement.AchievementJournal;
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

/** Succès des personnages, dans la sauvegarde SQLite. */
class JdbcAchievementRepositoryTest {

    @TempDir
    Path directory;

    private JdbcAchievementRepository achievements;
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
        JdbcCharacterRepository characters = new JdbcCharacterRepository(save);
        achievements = new JdbcAchievementRepository(save);
        Account account = new JdbcAccountRepository(save).add(new AccountDraft(new Username("admin"),
                new PasswordHash("hash"), "Admin", new SecretChallenge("Q ?", "A"), 0));
        owner = characters.add(new CharacterDraft(account.id(), new CharacterName("Vampyre"), Breed.IOP,
                Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(7411, 311)));
    }

    @Test
    void keepsProgressAndEarnedAchievements() {
        assertThat(achievements.load(owner.id()).earned()).isEmpty();

        achievements.saveProgress(owner.id(), List.of(new AchievementJournal.Advanced(8, 20, 1),
                new AchievementJournal.Advanced(8, 21, 3)));
        achievements.saveProgress(owner.id(), List.of(new AchievementJournal.Advanced(8, 21, 4)));
        AchievementJournal.Earned earned = new AchievementJournal.Earned(
                Instant.ofEpochMilli(1_800_000_000_123L), false);
        achievements.saveEarned(owner.id(), 8, earned);

        AchievementJournal journal = achievements.load(owner.id());
        assertThat(journal.progressOf(20)).isEqualTo(1);
        assertThat(journal.progressOf(21)).isEqualTo(4);
        assertThat(journal.earned()).containsExactly(Map.entry(8, earned));

        achievements.saveEarned(owner.id(), 8, new AchievementJournal.Earned(earned.at(), true));
        assertThat(achievements.load(owner.id()).find(8).orElseThrow().claimed()).isTrue();
    }

    @Test
    void forgetsAnAchievementAndItsObjectives() {
        achievements.saveProgress(owner.id(), List.of(new AchievementJournal.Advanced(8, 20, 1),
                new AchievementJournal.Advanced(9, 30, 2)));
        AchievementJournal.Earned earned = new AchievementJournal.Earned(Instant.ofEpochMilli(1), true);
        achievements.saveEarned(owner.id(), 8, earned);
        achievements.saveEarned(owner.id(), 9, earned);

        achievements.forget(owner.id(), 8, List.of(20));

        AchievementJournal journal = achievements.load(owner.id());
        assertThat(journal.earned()).containsOnlyKeys(9);
        assertThat(journal.progressOf(20)).isZero();
        assertThat(journal.progressOf(30)).isEqualTo(2);
    }
}
