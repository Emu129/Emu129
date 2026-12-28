package fr.emu129.application.service.character;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedBreeds;
import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemorySpellbookRepository;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.out.AllegianceNotification.AllegianceChanged.Event;
import fr.emu129.application.port.out.AllegianceNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.alignment.Allegiance;
import fr.emu129.domain.alignment.AllegianceView;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPosition;

class AllegiancesTest {

    private static final int MAP = 7411;

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final TestClock clock = new TestClock();
    private final FixedExperience experience = new FixedExperience();
    private final Inventories inventories = new Inventories(new InMemoryInventoryRepository(), characters, presence,
            experience, new Lives(characters, presence, clock));
    private final Allegiances allegiances = new Allegiances(characters, presence, new Progressions(characters,
            presence, experience, new Spellbooks(new InMemorySpellbookRepository(), new FixedBreeds()), inventories),
            clock);
    private final EnterGameService enterGame = new EnterGameService(maps, inventories, presence,
            new RecordingEventPublisher(), characters, new MapPosition(MAP, 311));
    private final RecordingConnection connection = new RecordingConnection();
    private final RecordingConnection witness = new RecordingConnection();
    private final CharacterId player;
    private final CharacterId offline;

    AllegiancesTest() {
        maps.saveAll(List.of(new GameMap(MAP, "v", "", 15, 17, MapCoordinates.UNKNOWN, "HhGaeaaaaa".repeat(479))));
        player = character("Recrue").id();
        offline = character("Absent").id();
        enterGame.enterGame(characters.findById(player).orElseThrow(), connection);
        enterGame.enterGame(character("Temoin"), witness);
        connection.received().clear();
        witness.received().clear();
    }

    private PlayerCharacter character(String name) {
        return characters.add(new CharacterDraft(new AccountId(1), new CharacterName(name), Breed.IOP, Gender.MALE,
                new Level(30), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO, new MapPosition(MAP, 100)));
    }

    private List<AllegianceNotification.AllegianceChanged> told() {
        return connection.received().stream().filter(AllegianceNotification.AllegianceChanged.class::isInstance)
                .map(AllegianceNotification.AllegianceChanged.class::cast).toList();
    }

    private static AllegianceNotification.AllegianceChanged told(Event event, Integer... values) {
        return new AllegianceNotification.AllegianceChanged(event, List.of(values));
    }

    @Test
    void joiningACityIsSavedAndSeenByEveryone() {
        assertThat(allegiances.join(player, Alignment.BONTA)).isTrue();

        assertThat(characters.findById(player).orElseThrow().allegiance())
                .isEqualTo(Allegiance.joining(Alignment.BONTA));
        assertThat(connection.received()).contains(new AllegianceNotification.SpecializationChanged(1));
        assertThat(witness.received()).anyMatch(MapNotification.AppearanceChanged.class::isInstance);
        assertThat(allegiances.join(player, Alignment.BONTA)).as("already a citizen").isFalse();
    }

    @Test
    void theClerkKnowsWhenHeChangedAndWhichCityLacksCitizens() {
        assertThat(allegiances.viewOf(player))
                .isEqualTo(new AllegianceView(Allegiance.NEUTRAL, AllegianceView.NEVER_CHANGED, Alignment.NEUTRAL));

        allegiances.join(player, Alignment.BONTA);
        clock.advance(Duration.ofDays(3));

        AllegianceView view = allegiances.viewOf(player);
        assertThat(view.daysSinceChange()).isEqualTo(3);
        assertThat(view.minority()).isEqualTo(Alignment.BRAKMAR);
        allegiances.join(offline, Alignment.BRAKMAR);
        assertThat(allegiances.viewOf(player).minority()).as("as many on both sides").isEqualTo(Alignment.NEUTRAL);
    }

    @Test
    void foldingTheWingsTellsWhatItCosts() {
        assertThat(allegiances.showWings(player, true)).as("a neutral has none").isFalse();
        allegiances.join(player, Alignment.BRAKMAR);
        allegiances.fought(player, 510, 0);
        connection.received().clear();

        assertThat(allegiances.showWings(player, false)).isTrue();

        assertThat(told()).containsExactly(told(Event.HONOUR_GIVEN_UP, 25), told(Event.GRADE_DOWN, 1));
        assertThat(allegiances.showWings(player, false)).as("already folded").isFalse();
        assertThat(allegiances.showWings(player, true)).isTrue();
        assertThat(allegiances.of(player).honour()).as("showing them again is free").isEqualTo(485);
    }

    @Test
    void fightsAndQuestsAnnounceWhatTheyChange() {
        allegiances.join(player, Alignment.BONTA);
        List<CharacterId> changed = new ArrayList<>();
        allegiances.onChange(changed::add);

        allegiances.fought(player, 600, 1);
        allegiances.fought(player, -50, -1);
        allegiances.raiseLevel(player, 3);
        allegiances.raiseLevel(player, 2);

        assertThat(told()).containsExactly(told(Event.HONOUR_WON, 600), told(Event.GRADE_UP, 2),
                told(Event.DISGRACE_WON, 1), told(Event.HONOUR_LOST, 50), told(Event.DISGRACE_REDEEMED, 1),
                told(Event.LEVEL_RAISED, 2, 3));
        assertThat(changed).as("nothing changed the last time").containsExactly(player, player, player);
    }

    @Test
    void someoneWhoIsNotPlayingKeepsHisAllegianceToo() {
        allegiances.join(offline, Alignment.BRAKMAR);
        allegiances.fought(offline, 200, 0);

        assertThat(characters.findById(offline).orElseThrow().allegiance().honour()).isEqualTo(200);
    }
}
