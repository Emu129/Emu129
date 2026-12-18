package fr.emu129.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.Optional;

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
import fr.emu129.domain.character.Title;

/** Titres des personnages et renommage, dans la sauvegarde SQLite. */
class JdbcTitleRepositoryTest {

    @TempDir
    Path directory;

    private JdbcCharacterRepository characters;
    private JdbcTitleRepository titles;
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
        titles = new JdbcTitleRepository(save);
        Account account = new JdbcAccountRepository(save).add(new AccountDraft(new Username("admin"),
                new PasswordHash("hash"), "Admin", new SecretChallenge("Q ?", "A"), 0));
        owner = characters.add(new CharacterDraft(account.id(), new CharacterName("Vampyre"), Breed.IOP,
                Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(7411, 311)));
    }

    @Test
    void keepsEveryTitleGrantedButWearsOnlyTheLastOne() {
        titles.grantAndWear(owner.id(), new Title(2));
        titles.grantAndWear(owner.id(), new Title(1, "Bou-Tal"));

        assertThat(titles.owned(owner.id())).containsExactly(new Title(1, "Bou-Tal"), new Title(2));
        assertThat(titles.worn(owner.id())).contains(new Title(1, "Bou-Tal"));

        titles.grantAndWear(owner.id(), new Title(1, "Ecaflip"));
        assertThat(titles.owned(owner.id())).containsExactly(new Title(1, "Ecaflip"), new Title(2));
    }

    @Test
    void wearsAnOwnedTitleOrNone() {
        titles.grantAndWear(owner.id(), new Title(2));
        titles.grantAndWear(owner.id(), new Title(8));

        titles.wear(owner.id(), Optional.of(2));
        assertThat(titles.worn(owner.id())).contains(new Title(2));

        titles.wear(owner.id(), Optional.empty());
        assertThat(titles.worn(owner.id())).isEmpty();
        assertThat(titles.owned(owner.id())).hasSize(2);
    }

    @Test
    void revokesATitle() {
        titles.grantAndWear(owner.id(), new Title(8));

        assertThat(titles.revoke(owner.id(), 8)).isTrue();
        assertThat(titles.revoke(owner.id(), 8)).isFalse();
        assertThat(titles.owned(owner.id())).isEmpty();
        assertThat(titles.worn(owner.id())).isEmpty();
    }

    @Test
    void titlesGoAwayWithTheirCharacter() {
        titles.grantAndWear(owner.id(), new Title(8));

        characters.remove(owner.id());

        assertThat(titles.owned(owner.id())).isEmpty();
    }

    @Test
    void renamesACharacter() {
        characters.updateName(owner.id(), new CharacterName("goule"));

        assertThat(characters.findById(owner.id()).orElseThrow().name().value()).isEqualTo("Goule");
        assertThat(characters.findByName("vampyre")).isEmpty();
    }
}
