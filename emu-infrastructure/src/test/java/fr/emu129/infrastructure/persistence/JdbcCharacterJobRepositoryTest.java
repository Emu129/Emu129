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
import fr.emu129.domain.job.CharacterJob;
import fr.emu129.domain.job.JobOptions;

/** Métiers des personnages, dans la sauvegarde SQLite. */
class JdbcCharacterJobRepositoryTest {

    @TempDir
    Path directory;

    private JdbcCharacterRepository characters;
    private JdbcCharacterJobRepository jobs;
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
        characters = new JdbcCharacterRepository(save);
        jobs = new JdbcCharacterJobRepository(save);
        Account account = new JdbcAccountRepository(save).add(new AccountDraft(new Username("admin"),
                new PasswordHash("hash"), "Admin", new SecretChallenge("Q ?", "A"), 0));
        owner = characters.add(new CharacterDraft(account.id(), new CharacterName("Vampyre"), Breed.IOP,
                Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(7411, 311)));
    }

    @Test
    void keepsJobsInLearningOrderAndUpdatesThemInPlace() {
        jobs.save(owner.id(), CharacterJob.learned(24));
        jobs.save(owner.id(), CharacterJob.learned(2));
        jobs.save(owner.id(), new CharacterJob(24, 12, 3_000, new JobOptions(5, 4)));

        assertThat(jobs.load(owner.id())).containsExactly(new CharacterJob(24, 12, 3_000, new JobOptions(5, 4)),
                CharacterJob.learned(2));
    }

    @Test
    void forgetsAJobAndLearnsTheNextOneLast() {
        jobs.save(owner.id(), CharacterJob.learned(24));
        jobs.save(owner.id(), CharacterJob.learned(2));

        assertThat(jobs.forget(owner.id(), 24)).isTrue();
        assertThat(jobs.forget(owner.id(), 24)).isFalse();
        jobs.save(owner.id(), CharacterJob.learned(28));

        assertThat(jobs.load(owner.id())).extracting(CharacterJob::jobId).containsExactly(2, 28);
    }

    @Test
    void jobsLeaveWithTheirCharacter() {
        jobs.save(owner.id(), CharacterJob.learned(24));

        characters.remove(owner.id());

        assertThat(jobs.load(owner.id())).isEmpty();
    }
}
