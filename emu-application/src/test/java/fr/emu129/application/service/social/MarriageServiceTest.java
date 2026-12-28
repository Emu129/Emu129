package fr.emu129.application.service.social;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryMarriages;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.social.MarriageUseCase.Joining;
import fr.emu129.application.port.in.social.MarriageUseCase.Presence;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PartyNotification;
import fr.emu129.application.service.character.Lives;
import fr.emu129.application.service.game.TeleportService;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCapabilities;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.Orientation;

class MarriageServiceTest {

    private static final int CHURCH = 2019;
    private static final int NEARBY = 100;
    private static final int TOO_FAR = 101;
    private static final int OTHER_CONTINENT = 102;
    private static final int PRIEST = -3;
    private static final int GROOM = 0;
    private static final int BRIDE = 1;
    private static final int GUEST = 2;
    private static final MapCoordinates NEARBY_PLACE = new MapCoordinates(12, 11, 1);

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final InMemoryInventoryRepository items = new InMemoryInventoryRepository();
    private final Inventories inventories = new Inventories(items, characters, presence, new FixedExperience(),
            new Lives(characters, presence, new TestClock()));
    private final MarriageService marriages = new MarriageService(presence, characters, new InMemoryMarriages(),
            inventories, maps, new TeleportService(presence, maps, characters, new RecordingEventPublisher()));
    private final List<PlayerCharacter> players = new ArrayList<>();
    private final List<RecordingConnection> connections = new ArrayList<>();

    @BeforeEach
    void gatherTheWedding() {
        saveMap(CHURCH, new MapCoordinates(6, 3, 1), "Continent Amaknien");
        saveMap(NEARBY, NEARBY_PLACE, "Continent Amaknien");
        saveMap(TOO_FAR, new MapCoordinates(17, 3, 1), "Continent Amaknien");
        saveMap(OTHER_CONTINENT, new MapCoordinates(6, 4, 1), "Incarnam");
        join("Fiance", Gender.MALE, 282);
        join("Fiancee", Gender.FEMALE, 297);
        join("Invite", Gender.MALE, 100);
        wear(GROOM, MarriageService.WEDDING_RING, EquipmentSlot.LEFT_RING);
        wear(BRIDE, MarriageService.WEDDING_RING, EquipmentSlot.RIGHT_RING);
    }

    private void saveMap(int id, MapCoordinates place, String superArea) {
        maps.saveAll(List.of(new GameMap(id, "v", "", 15, 17, place, "HhGaeaaaaa".repeat(479))));
        maps.place(id, "Village", "Amakna", superArea);
    }

    private void join(String name, Gender gender, int cell) {
        PlayerCharacter player = characters.add(new CharacterDraft(new AccountId(players.size() + 1),
                new CharacterName(name), Breed.IOP, gender, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT,
                Kamas.ZERO, new MapPosition(CHURCH, cell)));
        RecordingConnection connection = new RecordingConnection();
        presence.place(new OnlinePlayer(player, Orientation.SOUTH_EAST, connection));
        players.add(player);
        connections.add(connection);
    }

    private void wear(int player, int templateId, EquipmentSlot slot) {
        items.add(id(player), new ItemDraft(new ItemTemplate(templateId, "Objet", 9, ItemSuperType.RING, 1, 10, 1,
                List.of()), 1, Optional.of(slot), List.of()));
    }

    private CharacterId id(int player) {
        return players.get(player).id();
    }

    private void move(int player, int mapId, int cell) {
        presence.place(presence.find(id(player)).orElseThrow().standingAt(new MapPosition(mapId, cell),
                Orientation.SOUTH_EAST));
    }

    private <T extends GameNotification> List<T> received(int player, Class<T> type) {
        return connections.get(player).received().stream().filter(type::isInstance).map(type::cast).toList();
    }

    private void marry() {
        marriages.beginCeremony(id(GROOM), PRIEST);
        marriages.answerPriest(id(GROOM), true);
        marriages.answerPriest(id(BRIDE), true);
        assertThat(marriages.isMarried(id(GROOM))).isTrue();
    }

    @Test
    void thePriestAsksOneThenTheOtherInFrontOfTheGuests() {
        marriages.beginCeremony(id(GROOM), PRIEST);
        marriages.answerPriest(id(BRIDE), true);
        assertThat(received(GUEST, PartyNotification.MarriageAsked.class)).as("not her turn yet")
                .containsExactly(new PartyNotification.MarriageAsked(id(GROOM).value(), id(BRIDE).value(), PRIEST));

        marriages.answerPriest(id(GROOM), true);
        assertThat(received(GUEST, PartyNotification.MarriageAsked.class)).last()
                .isEqualTo(new PartyNotification.MarriageAsked(id(BRIDE).value(), id(GROOM).value(), PRIEST));
        assertThat(marriages.isMarried(id(GROOM))).isFalse();

        marriages.answerPriest(id(BRIDE), true);
        assertThat(received(GUEST, PartyNotification.MarriageConcluded.class)).containsExactly(
                new PartyNotification.MarriageConcluded(id(GROOM).value(), id(BRIDE).value(), PRIEST, true));
        assertThat(marriages.spouseOf(id(GROOM)).orElseThrow().character().id()).isEqualTo(id(BRIDE));
        assertThat(marriages.spouseOf(id(BRIDE)).orElseThrow().presence()).contains(new Presence(CHURCH, false));
        assertThat(marriages.spouseOf(id(GUEST))).isEmpty();
    }

    @Test
    void aRefusalEndsTheCeremony() {
        marriages.beginCeremony(id(GROOM), PRIEST);
        marriages.answerPriest(id(GROOM), true);
        marriages.answerPriest(id(BRIDE), false);
        marriages.answerPriest(id(BRIDE), true);

        assertThat(marriages.isMarried(id(BRIDE))).isFalse();
        assertThat(received(GROOM, PartyNotification.MarriageConcluded.class)).singleElement()
                .matches(concluded -> !concluded.married());
    }

    @Test
    void whoLeavesTheAltarIsNotMarried() {
        marriages.beginCeremony(id(GROOM), PRIEST);
        marriages.answerPriest(id(GROOM), true);
        move(GROOM, CHURCH, 150);
        marriages.answerPriest(id(BRIDE), true);
        assertThat(marriages.isMarried(id(BRIDE))).isFalse();

        move(GROOM, CHURCH, 282);
        marriages.beginCeremony(id(GROOM), PRIEST);
        marriages.leaveGame(id(BRIDE));
        assertThat(received(GUEST, PartyNotification.MarriageConcluded.class)).hasSize(2)
                .noneMatch(PartyNotification.MarriageConcluded::married);
    }

    @Test
    void thePriestSaysWhatIsMissing() {
        marriages.beginCeremony(id(GUEST), PRIEST);
        assertThat(received(GUEST, ChatNotification.Information.class))
                .containsExactly(new ChatNotification.Information(MarriageService.TWO_NEEDED));

        items.load(id(BRIDE)).items().forEach(ring -> items.move(ring.id(), Optional.empty()));
        marriages.beginCeremony(id(GROOM), PRIEST);
        assertThat(received(GROOM, ChatNotification.Information.class))
                .containsExactly(new ChatNotification.Information(MarriageService.RINGS_NEEDED));
        assertThat(received(GUEST, PartyNotification.MarriageAsked.class)).isEmpty();
    }

    @Test
    void nobodyMarriesTwice() {
        marry();
        move(BRIDE, NEARBY, 100);
        move(GUEST, CHURCH, 297);
        wear(GUEST, MarriageService.WEDDING_RING, EquipmentSlot.LEFT_RING);
        marriages.beginCeremony(id(GUEST), PRIEST);
        assertThat(received(GUEST, ChatNotification.Information.class))
                .containsExactly(new ChatNotification.Information(MarriageService.ALREADY_MARRIED.formatted("Fiance")));
    }

    @Test
    void spousesJoinEachOtherWhenTheyAreNotTooFarApart() {
        assertThat(marriages.joinSpouse(id(GROOM))).isEqualTo(new Joining.NotMarried());
        marry();
        assertThat(marriages.joinSpouse(id(GROOM))).as("same map").isEqualTo(new Joining.Impossible(Gender.FEMALE));
        move(BRIDE, TOO_FAR, 200);
        assertThat(marriages.joinSpouse(id(GROOM))).isEqualTo(new Joining.Impossible(Gender.FEMALE));
        assertThat(marriages.joinSpouse(id(BRIDE))).isEqualTo(new Joining.Impossible(Gender.MALE));
        move(BRIDE, OTHER_CONTINENT, 200);
        assertThat(marriages.joinSpouse(id(GROOM))).isEqualTo(new Joining.Impossible(Gender.FEMALE));

        move(BRIDE, NEARBY, 200);
        maps.restrict(NEARBY, new MapCapabilities(8));
        assertThat(marriages.joinSpouse(id(GROOM))).as("no teleport there").isEqualTo(new Joining.Impossible(Gender.FEMALE));
        maps.restrict(NEARBY, MapCapabilities.NONE);
        assertThat(marriages.joinSpouse(id(GROOM))).isEqualTo(new Joining.Joined());
        assertThat(presence.find(id(GROOM)).orElseThrow().mapId()).isEqualTo(NEARBY);
        assertThat(received(GROOM, MapNotification.TeleportedAway.class)).hasSize(1);
    }

    @Test
    void nobodyJoinsAFightOrAnAbsentSpouse() {
        marry();
        move(BRIDE, NEARBY, 200);
        presence.place(presence.find(id(BRIDE)).orElseThrow().inFight(true));
        assertThat(marriages.joinSpouse(id(GROOM))).isEqualTo(new Joining.Impossible(Gender.FEMALE));

        presence.remove(id(BRIDE));
        assertThat(marriages.joinSpouse(id(GROOM))).isEqualTo(new Joining.SpouseAway(Gender.FEMALE));
        assertThat(marriages.spouseOf(id(GROOM)).orElseThrow().presence()).isEmpty();
    }

    @Test
    void theCompassFollowsTheSpouseFromMapToMap() {
        marry();
        marriages.followSpouse(id(GROOM), true);
        assertThat(marriages.spouseOf(id(GROOM)).orElseThrow().followed()).isTrue();
        move(BRIDE, NEARBY, 200);
        marriages.arrived(id(BRIDE));
        assertThat(received(GROOM, PartyNotification.CompassPointed.class)).last()
                .isEqualTo(new PartyNotification.CompassPointed(NEARBY_PLACE));

        marriages.leaveGame(id(BRIDE));
        assertThat(received(GROOM, PartyNotification.CompassCleared.class)).hasSize(1);
        assertThat(marriages.spouseOf(id(GROOM)).orElseThrow().followed()).isFalse();
    }

    @Test
    void aDivorceFreesBothSpouses() {
        marry();
        marriages.divorce(id(BRIDE));
        assertThat(marriages.isMarried(id(GROOM))).isFalse();
        assertThat(marriages.isMarried(id(BRIDE))).isFalse();
        assertThat(received(GROOM, PartyNotification.Divorced.class))
                .containsExactly(new PartyNotification.Divorced("Fiancee"));
        assertThat(received(BRIDE, PartyNotification.Divorced.class))
                .containsExactly(new PartyNotification.Divorced("Fiance"));
    }
}
