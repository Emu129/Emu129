package fr.emu129.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.Instant;
import java.util.Set;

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
import fr.emu129.domain.quest.QuestProgress;

/** Quêtes des personnages, dans la sauvegarde SQLite. */
class JdbcCharacterQuestRepositoryTest {

    @TempDir
    Path directory;

    private JdbcCharacterRepository characters;
    private JdbcCharacterQuestRepository quests;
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
        quests = new JdbcCharacterQuestRepository(save);
        Account account = new JdbcAccountRepository(save).add(new AccountDraft(new Username("admin"),
                new PasswordHash("hash"), "Admin", new SecretChallenge("Q ?", "A"), 0));
        owner = characters.add(new CharacterDraft(account.id(), new CharacterName("Vampyre"), Breed.IOP,
                Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(7411, 311)));
    }

    @Test
    void keepsQuestsInStartingOrderAndUpdatesThemInPlace() {
        quests.save(owner.id(), new QuestProgress(184, 349, Set.of(), false));
        quests.save(owner.id(), new QuestProgress(183, 348, Set.of(), false));
        quests.save(owner.id(), new QuestProgress(184, 349, Set.of(785, 757), false));
        quests.save(owner.id(), new QuestProgress(183, 348, Set.of(), true));

        assertThat(quests.load(owner.id())).containsExactly(new QuestProgress(184, 349, Set.of(757, 785), false),
                new QuestProgress(183, 348, Set.of(), true));
    }

    @Test
    void remembersWhenAQuestEnded() {
        Instant end = Instant.parse("2026-12-27T10:15:30.123Z");
        quests.save(owner.id(), new QuestProgress(183, 348, Set.of(), true).finishedOn(end));

        assertThat(quests.load(owner.id())).singleElement()
                .satisfies(quest -> assertThat(quest.finishedAt()).contains(end));
    }

    @Test
    void forgetsAQuestWhichCanBeStartedAgain() {
        quests.save(owner.id(), new QuestProgress(183, 348, Set.of(), true));

        assertThat(quests.forget(owner.id(), 183)).isTrue();
        assertThat(quests.forget(owner.id(), 183)).isFalse();
        assertThat(quests.load(owner.id())).isEmpty();
    }
}
