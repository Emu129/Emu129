package fr.emu129.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.List;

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
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemShortcut;

/** Barre d'objets des personnages, dans la sauvegarde SQLite. */
class JdbcItemShortcutRepositoryTest {

    @TempDir
    Path directory;

    private JdbcCharacterRepository characters;
    private JdbcItemShortcutRepository shortcuts;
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
        shortcuts = new JdbcItemShortcutRepository(save);
        Account account = new JdbcAccountRepository(save).add(new AccountDraft(new Username("admin"),
                new PasswordHash("hash"), "Admin", new SecretChallenge("Q ?", "A"), 0));
        owner = characters.add(new CharacterDraft(account.id(), new CharacterName("Vampyre"), Breed.IOP,
                Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(7411, 311)));
    }

    @Test
    void keepsTheItemAndItsEffectsByCell() {
        ItemShortcut hat = new ItemShortcut(28, 8243, List.of(ItemEffect.fixed(125, 20), new ItemEffect(100, 1, 5)));
        ItemShortcut bread = new ItemShortcut(1, 468, List.of());

        shortcuts.save(owner.id(), hat);
        shortcuts.save(owner.id(), bread);

        assertThat(shortcuts.load(owner.id())).containsExactly(bread, hat);
    }

    @Test
    void replacesThenDeletesAShortcut() {
        shortcuts.save(owner.id(), new ItemShortcut(2, 8243, List.of(ItemEffect.fixed(125, 20))));
        ItemShortcut after = new ItemShortcut(2, 311, List.of());

        shortcuts.save(owner.id(), after);
        assertThat(shortcuts.load(owner.id())).containsExactly(after);

        shortcuts.delete(owner.id(), 2);
        assertThat(shortcuts.load(owner.id())).isEmpty();
    }

    @Test
    void shortcutsGoAwayWithTheirCharacter() {
        shortcuts.save(owner.id(), new ItemShortcut(2, 8243, List.of(ItemEffect.fixed(125, 20))));

        characters.remove(owner.id());

        assertThat(shortcuts.load(owner.id())).isEmpty();
    }
}
