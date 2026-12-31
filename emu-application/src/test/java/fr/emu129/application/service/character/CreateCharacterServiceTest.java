package fr.emu129.application.service.character;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryCharacterCountStore;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.port.in.character.CreateCharacterCommand;
import fr.emu129.application.port.in.character.CreateCharacterResult;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterCreated;
import fr.emu129.domain.character.CharacterCreating;
import fr.emu129.domain.character.CharacterRules;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.LevelGains;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.character.StartingConditions;
import fr.emu129.domain.world.MapPosition;

class CreateCharacterServiceTest {

    private static final AccountId ACCOUNT = new AccountId(1);
    private static final StartingConditions START =
            new StartingConditions(new MapPosition(100, 200), new Level(1), Kamas.ZERO);

    private static final MapPosition CRA_START = new MapPosition(10292, 284);

    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final RecordingEventPublisher events = new RecordingEventPublisher();
    private final InMemoryCharacterCountStore counts = new InMemoryCharacterCountStore();
    private final CreateCharacterService service =
            new CreateCharacterService(characters, events, new CharacterRules(Optional.empty(), START.level(), START.kamas(), 2,
                    LevelGains.CLASSIC), breed -> breed == Breed.CRA ? CRA_START : START.position(), new FixedExperience(),
                    new CharacterCounts(4007, characters, counts), account -> account.equals(ACCOUNT) ? 2 : 3);

    private CreateCharacterResult create(AccountId account, String name, int breedId) {
        return service.createCharacter(new CreateCharacterCommand(account, name, breedId, 1, 0xFF0000, -1, 0xFF));
    }

    @Test
    void createsCharacterWithStartingConditions() {
        CreateCharacterResult result = create(ACCOUNT, "bou-tal", Breed.IOP.id());

        assertThat(result).isInstanceOf(CreateCharacterResult.Created.class);
        PlayerCharacter created = ((CreateCharacterResult.Created) result).character();
        assertThat(created.name().value()).isEqualTo("Bou-Tal");
        assertThat(created.breed()).isEqualTo(Breed.IOP);
        assertThat(created.gender()).isEqualTo(Gender.FEMALE);
        assertThat(created.position()).isEqualTo(new MapPosition(100, 200));
        assertThat(created.colors().secondary().isDefault()).isTrue();
        assertThat(created.progress()).isEqualTo(new Progress(0, 0, 0));
        assertThat(events.published()).last().isEqualTo(new CharacterCreated(created));
    }

    @Test
    void eachClassStartsAtItsOwnPlace() {
        assertThat(create(ACCOUNT, "Archer", Breed.CRA.id())).isInstanceOfSatisfying(CreateCharacterResult.Created.class,
                created -> assertThat(created.character().position()).isEqualTo(CRA_START));
    }

    @Test
    void refusesInvalidOrDuplicateNames() {
        create(ACCOUNT, "Alpha", 1);
        assertThat(create(new AccountId(2), "alpha", 1)).isInstanceOf(CreateCharacterResult.NameAlreadyTaken.class);
        assertThat(create(ACCOUNT, "x", 1)).isInstanceOf(CreateCharacterResult.InvalidName.class);
    }

    @Test
    void refusesWhenAccountIsFull() {
        create(ACCOUNT, "Alpha", 1);
        create(ACCOUNT, "Beta", 1);
        assertThat(create(ACCOUNT, "Gamma", 1)).isInstanceOf(CreateCharacterResult.AccountFull.class);
        assertThat(counts.findByAccount(ACCOUNT)).isEqualTo(Map.of(4007, 2));

        AccountId other = new AccountId(2);
        create(other, "Delta", 1);
        create(other, "Epsilon", 1);
        assertThat(create(other, "Zeta", 1)).as("one more slot").isInstanceOf(CreateCharacterResult.Created.class);
        assertThat(create(other, "Eta", 1)).isInstanceOf(CreateCharacterResult.AccountFull.class);
    }

    @Test
    void refusesUnknownBreed() {
        assertThat(create(ACCOUNT, "Delta", 13)).isInstanceOf(CreateCharacterResult.InvalidAppearance.class);
    }

    @Test
    void subscribersCanChangeStartOrVeto() {
        events.onEvent(CharacterCreating.class, event -> {
            if (event.breed() == Breed.SRAM) {
                event.veto("no Sram today");
            } else {
                event.changeStartingConditions(new StartingConditions(new MapPosition(1, 2), new Level(200), Kamas.ZERO));
            }
        });

        PlayerCharacter iop = ((CreateCharacterResult.Created) create(ACCOUNT, "Iopette", Breed.IOP.id())).character();
        assertThat(iop.level()).isEqualTo(new Level(200));
        assertThat(iop.progress()).isEqualTo(new Progress(FixedExperience.floorOf(200), 995, 199));
        assertThat(create(ACCOUNT, "Sramy", Breed.SRAM.id())).isEqualTo(new CreateCharacterResult.Vetoed("no Sram today"));
        assertThat(characters.all()).hasSize(1);
    }
}
