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
import fr.emu129.domain.item.EquipmentSet;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemId;

/** Ensembles d'équipement rapide, dans la sauvegarde SQLite. */
class JdbcEquipmentSetRepositoryTest {

    @TempDir
    Path directory;

    private JdbcCharacterRepository characters;
    private JdbcEquipmentSetRepository sets;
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
        sets = new JdbcEquipmentSetRepository(save);
        Account account = new JdbcAccountRepository(save).add(new AccountDraft(new Username("admin"),
                new PasswordHash("hash"), "Admin", new SecretChallenge("Q ?", "A"), 0));
        owner = characters.add(new CharacterDraft(account.id(), new CharacterName("Vampyre"), Breed.IOP,
                Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(7411, 311)));
    }

    @Test
    void keepsTheItemsAndTheirEffects() {
        EquipmentSet set = new EquipmentSet(2, 40, "Sagesse", List.of(
                new EquipmentSet.Piece(EquipmentSlot.AMULET, new ItemId(12), 39, List.of()),
                new EquipmentSet.Piece(EquipmentSlot.HAT, new ItemId(9), 8243,
                        List.of(ItemEffect.fixed(125, 20), new ItemEffect(100, 1, 5)))));
        sets.save(owner.id(), new EquipmentSet(5, 1, "Vide", List.of()));

        sets.save(owner.id(), set);

        assertThat(sets.load(owner.id())).containsExactly(set, new EquipmentSet(5, 1, "Vide", List.of()));
    }

    @Test
    void replacesThenDeletesASet() {
        sets.save(owner.id(), new EquipmentSet(0, 1, "Avant", List.of(new EquipmentSet.Piece(EquipmentSlot.HAT,
                new ItemId(9), 8243, List.of(ItemEffect.fixed(125, 20))))));
        EquipmentSet after = new EquipmentSet(0, 3, "Après", List.of(new EquipmentSet.Piece(EquipmentSlot.HAT,
                new ItemId(10), 8244, List.of())));

        sets.save(owner.id(), after);
        assertThat(sets.load(owner.id())).containsExactly(after);

        sets.delete(owner.id(), 0);
        assertThat(sets.load(owner.id())).isEmpty();
    }

    @Test
    void setsGoAwayWithTheirCharacter() {
        sets.save(owner.id(), new EquipmentSet(0, 1, "Ensemble", List.of(new EquipmentSet.Piece(EquipmentSlot.HAT,
                new ItemId(9), 8243, List.of(ItemEffect.fixed(125, 20))))));

        characters.remove(owner.id());

        assertThat(sets.load(owner.id())).isEmpty();
    }
}
