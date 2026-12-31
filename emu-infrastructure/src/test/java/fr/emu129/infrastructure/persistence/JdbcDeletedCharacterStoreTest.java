package fr.emu129.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.Instant;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;

import fr.emu129.application.port.out.CharacterTransferStore.Transfer;
import fr.emu129.application.port.out.DeletedCharacterStore.DeletedCharacter;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.world.MapPosition;

class JdbcDeletedCharacterStoreTest {

    private static final AccountId PLAYER = new AccountId(1);
    private static final Instant NOON = Instant.parse("2026-12-31T12:00:00Z");

    @TempDir
    Path directory;

    private JdbcClient jdbc;
    private JdbcCharacterRepository characters;
    private JdbcDeletedCharacterStore deleted;
    private PlayerCharacter bob;
    private PlayerCharacter alice;

    @BeforeEach
    void createSave() {
        SQLiteConfig config = new SQLiteConfig();
        config.enforceForeignKeys(true);
        SQLiteDataSource dataSource = new SQLiteDataSource(config);
        dataSource.setUrl("jdbc:sqlite:" + directory.resolve("save.db"));
        TestSave.create(dataSource);
        jdbc = JdbcClient.create(dataSource);
        jdbc.sql("INSERT INTO accounts (id, username, password_hash, nickname, secret_question, secret_answer) "
                + "VALUES (1, 'joueur', 'x', 'Joueur', '', '')").update();
        characters = new JdbcCharacterRepository(jdbc);
        deleted = new JdbcDeletedCharacterStore(jdbc);
        bob = create("Bob");
        alice = create("Alice");
    }

    private PlayerCharacter create(String name) {
        return characters.add(new CharacterDraft(PLAYER, new CharacterName(name), Breed.IOP, Gender.MALE,
                new Level(80), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO, new MapPosition(7411, 311)));
    }

    private long rows(String table) {
        return jdbc.sql("SELECT COUNT(*) FROM " + table).query(Long.class).single();
    }

    @Test
    void theRestOfTheGameNoLongerSeesIt() {
        deleted.setAside(bob.id(), NOON);

        assertThat(characters.findByAccount(PLAYER)).containsExactly(alice);
        assertThat(characters.findById(bob.id())).isEmpty();
        assertThat(characters.findByName("bob")).isEmpty();
        assertThat(characters.existsByName(bob.name())).isFalse();
        assertThat(characters.countByAccount(PLAYER)).isEqualTo(1);
        assertThat(characters.countByAccounts()).isEqualTo(Map.of(PLAYER, 1));
        assertThat(characters.countByAlignment(Alignment.NEUTRAL)).isEqualTo(1);
        assertThat(new JdbcCommunitySource(jdbc).load().characters()).extracting(row -> row.name())
                .containsExactly("Alice");
        assertThat(deleted.findByAccount(PLAYER)).containsExactly(new DeletedCharacter(bob, NOON));
        assertThat(deleted.findByAccount(new AccountId(2))).isEmpty();
    }

    @Test
    void itKeepsItsOwnThingsAndLosesItsTies() {
        long id = bob.id().value();
        jdbc.sql("INSERT INTO character_jobs (character_id, job_id, position, level, experience) "
                + "VALUES (?, 2, 0, 1, 0)").param(id).update();
        jdbc.sql("INSERT INTO marriages (first_character_id, second_character_id) VALUES (?, ?)")
                .params(alice.id().value(), id).update();
        jdbc.sql("INSERT INTO mounts (character_id, model_id, name, gender, level, place, park_map_id, park_cell_id) "
                + "VALUES (?, 10, 'Dinde', 0, 1, 'STABLE', 8743, 200)").param(id).update();

        deleted.setAside(bob.id(), NOON);

        assertThat(rows("marriages")).isZero();
        assertThat(rows("character_jobs")).isEqualTo(1);
        assertThat(new JdbcCommunitySource(jdbc).load().jobs()).isEmpty();
        assertThat(rows("mounts WHERE park_cell_id IS NULL")).as("back in the stable").isEqualTo(1);
    }

    @Test
    void aTransferMovesTheCharacterAndEndsTheProposal() {
        JdbcCharacterTransferStore transfers = new JdbcCharacterTransferStore(jdbc);
        AccountId receiver = new AccountId(2);
        transfers.propose(bob.id(), new AccountId(3));
        transfers.propose(bob.id(), receiver);
        transfers.propose(alice.id(), receiver);
        assertThat(transfers.findInvolving(new AccountId(3))).isEmpty();
        assertThat(transfers.findInvolving(PLAYER)).containsExactly(new Transfer(bob, receiver),
                new Transfer(alice, receiver));

        transfers.withdraw(alice.id());
        transfers.complete(transfers.findInvolving(receiver).getFirst());

        assertThat(characters.findByAccount(PLAYER)).containsExactly(alice);
        assertThat(characters.findByAccount(receiver)).extracting(PlayerCharacter::name).containsExactly(bob.name());
        assertThat(transfers.findInvolving(receiver)).isEmpty();

        transfers.propose(alice.id(), receiver);
        deleted.setAside(alice.id(), NOON);
        assertThat(rows("character_transfers")).as("a deleted character is no longer given").isZero();
    }

    @Test
    void anAccountBoundItemIsFoundInTheBagAndInTheBagOfTheMount() {
        JdbcCharacterTransferStore transfers = new JdbcCharacterTransferStore(jdbc);
        jdbc.sql("INSERT INTO character_items (id, character_id, template_id, quantity) VALUES (5, ?, 2411, 1)")
                .param(bob.id().value()).update();
        jdbc.sql("INSERT INTO character_item_effects VALUES (5, 0, 125, 1, 1, '')").update();
        assertThat(transfers.carriesAccountBoundItem(bob.id())).as("an ordinary item").isFalse();
        jdbc.sql("INSERT INTO character_item_effects VALUES (5, 1, 3043, 0, 0, '')").update();
        assertThat(transfers.carriesAccountBoundItem(bob.id())).isTrue();
        assertThat(transfers.carriesAccountBoundItem(alice.id())).isFalse();

        jdbc.sql("INSERT INTO mounts (id, character_id, model_id, name, gender, level, place) "
                + "VALUES (3, ?, 10, 'Dinde', 0, 1, 'EQUIPPED')").param(alice.id().value()).update();
        jdbc.sql("INSERT INTO mount_items VALUES (7, 3, 2411, 1)").update();
        jdbc.sql("INSERT INTO mount_item_effects VALUES (7, 0, 3043, 0, 0, '')").update();
        assertThat(transfers.carriesAccountBoundItem(alice.id())).isTrue();
    }

    @Test
    void itComesBackUnderAFreeName() {
        deleted.setAside(bob.id(), NOON);
        create("Bob");

        deleted.restore(bob.id(), new CharacterName("Carole"));

        assertThat(characters.findById(bob.id())).contains(bob.renamed(new CharacterName("Carole")));
        assertThat(deleted.findByAccount(PLAYER)).isEmpty();
    }

    @Test
    void onlyTheOldOnesAreErased() {
        deleted.setAside(bob.id(), NOON);
        deleted.setAside(alice.id(), NOON.plusSeconds(1));

        deleted.eraseBefore(NOON.plusSeconds(1));

        assertThat(deleted.findByAccount(PLAYER)).extracting(found -> found.character().name())
                .containsExactly(alice.name());
        assertThat(rows("characters")).isEqualTo(1);
    }
}
