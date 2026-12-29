package fr.emu129.application.service.inventory;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.game.TeleportService;
import fr.emu129.domain.account.AccountId;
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
import fr.emu129.domain.item.Accessories;
import fr.emu129.domain.item.UseAction;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCapabilities;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;

/** Qui rejoint celui qui souffle dans sa corne. */
class PartyRalliesTest {

    private static final int HERE = 100;
    private static final int NEAR = 101;
    private static final int FAR = 102;
    private static final int DUNGEON = 103;
    private static final int WABBITS = 104;
    private static final int BEGINNERS = 105;
    private static final int CLOSED = 106;
    private static final UseAction.RallyParty HORN = new UseAction.RallyParty(50, 300);

    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final TestClock clock = new TestClock();
    private final List<CharacterId> party = new ArrayList<>();
    private final Set<CharacterId> busy = new HashSet<>();
    private final RecordingConnection callerSees = new RecordingConnection();
    private final RecordingConnection friendSees = new RecordingConnection();
    private final PartyRallies rallies = new PartyRallies(presence, maps,
            new TeleportService(presence, maps, characters, new RecordingEventPublisher()), id -> party, busy::contains,
            mapId -> mapId == DUNGEON, clock);
    private PlayerCharacter caller;

    @BeforeEach
    void placeEveryone() {
        map(HERE, 0, 0, "Continent");
        map(NEAR, -20, 29, "Continent");
        map(FAR, -20, 30, "Continent");
        map(DUNGEON, 1, 0, "Continent");
        map(WABBITS, 2, 0, "Continent");
        map(BEGINNERS, 0, 1, "Incarnam");
        map(CLOSED, 0, 2, "Continent");
        maps.moveToArea(WABBITS, 1);
        maps.restrict(CLOSED, new MapCapabilities(8));
        caller = join("Appelant", HERE, callerSees);
    }

    private void map(int id, int x, int y, String superArea) {
        maps.saveAll(List.of(new GameMap(id, "v", "", 15, 17, new MapCoordinates(x, y, 1), "HhGaeaaaaa".repeat(479))));
        maps.place(id, "Lieu", "Zone", superArea);
    }

    private PlayerCharacter join(String name, int mapId, RecordingConnection connection) {
        PlayerCharacter character = characters.add(new CharacterDraft(new AccountId(1), new CharacterName(name), Breed.IOP,
                Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO, new MapPosition(mapId, 100)));
        place(character, connection, false);
        party.add(character.id());
        return character;
    }

    private void place(PlayerCharacter character, RecordingConnection connection, boolean fighting) {
        presence.place(new OnlinePlayer(character, Orientation.SOUTH_EAST, connection, Optional.empty(), false,
                Accessories.NONE, fighting));
    }

    private OnlinePlayer online(PlayerCharacter character) {
        return presence.find(character.id()).orElseThrow();
    }

    private List<OnlinePlayer> call() {
        callerSees.received().clear();
        return rallies.answering(online(caller), HORN);
    }

    private String told() {
        return callerSees.received().stream().map(ChatNotification.Information.class::cast)
                .map(ChatNotification.Information::text).reduce("", (one, other) -> one + other);
    }

    @Test
    void thoseWhoAreNearJoinTheCaller() {
        PlayerCharacter friend = join("Ami", NEAR, friendSees);

        List<OnlinePlayer> answering = call();
        assertThat(answering).extracting(player -> player.character().id()).containsExactly(friend.id());
        assertThat(callerSees.received()).isEmpty();

        rallies.bring(online(caller), answering);
        assertThat(online(friend).character().position()).isEqualTo(new MapPosition(HERE, 100));
        assertThat(friendSees.received()).hasAtLeastOneElementOfType(MapNotification.TeleportedAway.class);
        assertThat(call()).isEmpty();
        assertThat(told()).contains("dans 300 secondes");
        clock.advance(Duration.ofSeconds(300));
        assertThat(call()).isEmpty();
        assertThat(told()).as("he is already here").contains("Aucun membre");
    }

    @Test
    void thoseWhoAreTooFarStay() {
        join("Loin", FAR, friendSees);
        join("Debutant", BEGINNERS, friendSees);

        assertThat(call()).isEmpty();
        assertThat(told()).contains("Trop loin").contains("Loin, Debutant");
    }

    @Test
    void nobodyIsTornFromWhatHeDoes() {
        place(join("Combattant", NEAR, friendSees), friendSees, true);
        busy.add(join("Commercant", NEAR, friendSees).id());
        join("Explorateur", DUNGEON, friendSees);
        join("Insulaire", WABBITS, friendSees);
        join("Prisonnier", CLOSED, friendSees);

        assertThat(call()).isEmpty();
        assertThat(told()).startsWith("Ne peut pas te rejoindre")
                .contains("Combattant, Commercant, Explorateur, Insulaire, Prisonnier");
    }

    @Test
    void theHornIsMuteWhereNobodyMayArrive() {
        assertThat(List.of(HERE, NEAR, FAR, BEGINNERS)).allMatch(rallies::isOpen);
        assertThat(List.of(DUNGEON, WABBITS, CLOSED)).noneMatch(rallies::isOpen);
    }
}
