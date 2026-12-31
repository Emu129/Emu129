package fr.emu129.application.service.character;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.InMemoryCharacterCountStore;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.port.in.character.DeleteCharacterCommand;
import fr.emu129.application.port.in.character.DeleteCharacterResult;
import fr.emu129.domain.account.Account;
import fr.emu129.domain.account.AccountId;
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
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.world.MapPosition;

class DeleteCharacterServiceTest {

    private static final Account OWNER = account(1);
    private static final Account STRANGER = account(2);

    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final InMemoryCharacterCountStore counts = new InMemoryCharacterCountStore();
    private final CharacterCounts characterCounts = new CharacterCounts(4007, characters, counts);
    private final DeleteCharacterService service =
            new DeleteCharacterService(characters, new RecordingEventPublisher(), characterCounts,
                    characters::remove);

    private static Account account(long id) {
        return new Account(new AccountId(id), new Username("user" + id), new PasswordHash("x"), "User",
                new SecretChallenge("Color?", "Blue"), 0, false);
    }

    private PlayerCharacter characterAtLevel(int level) {
        return characters.add(new CharacterDraft(OWNER.id(), new CharacterName("Haut"), Breed.FECA, Gender.MALE,
                new Level(level), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO, new MapPosition(1, 1)));
    }

    @Test
    void lowLevelCharacterIsDeletedWithoutAnswer() {
        PlayerCharacter character = characterAtLevel(5);
        characterCounts.refreshAll();
        assertThat(counts.findByAccount(OWNER.id())).isEqualTo(Map.of(4007, 1));
        assertThat(service.deleteCharacter(new DeleteCharacterCommand(OWNER, character.id(), "")))
                .isInstanceOf(DeleteCharacterResult.Deleted.class);
        assertThat(characters.all()).isEmpty();
        assertThat(counts.findByAccount(OWNER.id())).isEmpty();
    }

    @Test
    void highLevelCharacterNeedsTheSecretAnswer() {
        PlayerCharacter character = characterAtLevel(50);
        assertThat(service.deleteCharacter(new DeleteCharacterCommand(OWNER, character.id(), "red")))
                .isInstanceOf(DeleteCharacterResult.WrongSecretAnswer.class);
        assertThat(service.deleteCharacter(new DeleteCharacterCommand(OWNER, character.id(), " BLUE ")))
                .isInstanceOf(DeleteCharacterResult.Deleted.class);
    }

    @Test
    void cannotDeleteSomeoneElsesCharacter() {
        PlayerCharacter character = characterAtLevel(5);
        assertThat(service.deleteCharacter(new DeleteCharacterCommand(STRANGER, character.id(), "")))
                .isInstanceOf(DeleteCharacterResult.NotFound.class);
        assertThat(characters.all()).hasSize(1);
    }
}
