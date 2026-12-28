package fr.emu129.application.service.world;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemoryTeleporters;
import fr.emu129.application.fake.ManualFightScheduler;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.SceneryMaps;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.game.MovementResult;
import fr.emu129.application.port.in.world.UseInteractiveObjectUseCase.ObjectFrame;
import fr.emu129.application.port.in.world.UseInteractiveObjectUseCase.Passage;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.service.character.Lives;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.game.MoveService;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.account.AccountId;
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
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.Gate;
import fr.emu129.domain.world.InteractiveObjectFrame;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.Orientation;
import fr.emu129.domain.world.PathStep;

/** Leviers, dalles et portes qui s'ouvrent quelque temps. */
class GatesTest {

    private static final int MAP = 2017;
    private static final int NEXT_MAP = 2018;
    private static final int CELLS = 479;
    private static final String GROUND = "HhGaeaaaaa";
    private static final String WALL = "Hhaaeaaaaa";
    private static final int DOOR = 192;
    private static final int LEVER = 181;
    private static final int FIRST_PLATE = 238;
    private static final int SECOND_PLATE = 253;
    private static final int STEPPED_DOOR = 300;
    private static final int LARVA_SKIN = 362;

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final RecordingEventPublisher events = new RecordingEventPublisher();
    private final Lives lives = new Lives(characters, presence, new TestClock());
    private final Inventories inventories = new Inventories(new InMemoryInventoryRepository(), characters, presence,
            new FixedExperience(), lives);
    private final ManualFightScheduler scheduler = new ManualFightScheduler();
    private final EnterGameService enterGame = new EnterGameService(maps, inventories, presence, events, characters,
            new MapPosition(MAP, 311));
    private final MoveService move = new MoveService(presence, maps, new InMemoryTeleporters(), characters, events,
            lives, inventories);
    private final Map<MapPosition, Integer> ground = new HashMap<>();
    private final Gates gates;
    private final RecordingConnection first = new RecordingConnection();
    private final PlayerCharacter leader;
    private final PlayerCharacter friend;

    GatesTest() {
        StringBuilder cells = new StringBuilder(GROUND.repeat(CELLS));
        cells.replace(DOOR * 10, DOOR * 10 + 10, WALL);
        cells.replace(STEPPED_DOOR * 10, STEPPED_DOOR * 10 + 10, WALL);
        SceneryMaps.placeObject(cells, LEVER, Gates.LOWERED_LEVER_GRAPHIC);
        maps.saveAll(List.of(
                new GameMap(MAP, "v", "", 15, 17, new MapCoordinates(4, -19, 440), cells.toString()),
                new GameMap(NEXT_MAP, "v", "", 15, 17, new MapCoordinates(4, -20, 440), GROUND.repeat(CELLS))));
        gates = new Gates(() -> List.of(
                new Gate(1, at(MAP, DOOR), at(MAP, DOOR), at(MAP, LEVER),
                        List.of(player(FIRST_PLATE), player(SECOND_PLATE)), Duration.ofSeconds(30), Optional.empty()),
                new Gate(2, at(MAP, STEPPED_DOOR), at(MAP, STEPPED_DOOR), Set.of(), List.of(player(400)),
                        Duration.ofSeconds(30), Optional.empty()),
                maze(3, 10, 11), maze(4, 20, 21),
                new Gate(5, at(NEXT_MAP, 50), at(NEXT_MAP, 50), at(NEXT_MAP, 51),
                        List.of(new Gate.Condition(Gate.Occupant.ITEM, at(NEXT_MAP, 52), OptionalInt.of(LARVA_SKIN))),
                        Duration.ofSeconds(30), Optional.empty())), presence, maps, scheduler);
        gates.watch(position -> ground.containsKey(position) ? OptionalInt.of(ground.get(position))
                : OptionalInt.empty(), mapId -> Set.of());
        move.readLayoutsWith(gates::layoutOf);
        move.onArrival(gates::steppedOn);
        leader = add("Meneur", FIRST_PLATE);
        friend = add("Compagnon", 254);
        enterGame.enterGame(leader, first, false);
        enterGame.enterGame(friend, new RecordingConnection(), false);
        first.received().clear();
    }

    /** Une porte de labyrinthe sans condition, de la carte suivante. */
    private static Gate maze(int id, int door, int lever) {
        return new Gate(id, at(NEXT_MAP, door), at(NEXT_MAP, door), at(NEXT_MAP, lever), List.of(),
                Duration.ofSeconds(30), Optional.of("MAZE"));
    }

    private static Gate.Condition player(int cellId) {
        return new Gate.Condition(Gate.Occupant.PLAYER, at(MAP, cellId), OptionalInt.empty());
    }

    private static Set<MapPosition> at(int mapId, int cellId) {
        return Set.of(new MapPosition(mapId, cellId));
    }

    private PlayerCharacter add(String name, int cellId) {
        return characters.add(new CharacterDraft(new AccountId(name.length()), new CharacterName(name), Breed.IOP,
                Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(MAP, cellId)));
    }

    private void walk(PlayerCharacter walker, int cellId) {
        presence.place(presence.find(walker.id()).orElseThrow().standingAt(new MapPosition(MAP, cellId),
                Orientation.SOUTH_EAST));
        gates.steppedOn(new MapPosition(MAP, cellId));
    }

    private boolean isOpen(int mapId, int cellId) {
        return gates.layoutOf(maps.findById(mapId).orElseThrow()).isWalkable(cellId);
    }

    @Test
    void aLeverOpensTheDoorOnlyWhenEachPlateIsOccupied() {
        MapPosition lever = new MapPosition(MAP, LEVER);
        assertThat(gates.pull(lever)).isTrue();
        assertThat(first.received()).as("the lever moves alone").containsExactly(
                new GameNotification.InteractiveObjectChanged(LEVER, InteractiveObjectFrame.PULLED_DOWN, false));
        assertThat(isOpen(MAP, DOOR)).isFalse();
        assertThat(gates.pull(lever)).as("it has not come back yet").isFalse();
        scheduler.runNext();

        walk(friend, SECOND_PLATE);
        first.received().clear();
        assertThat(gates.pull(lever)).isTrue();
        assertThat(first.received()).containsExactly(
                new GameNotification.PassagesChanged(List.of(DOOR), true),
                new GameNotification.InteractiveObjectChanged(DOOR, InteractiveObjectFrame.OPENING, false),
                new GameNotification.InteractiveObjectChanged(LEVER, InteractiveObjectFrame.PULLED_DOWN, false));
        assertThat(isOpen(MAP, DOOR)).isTrue();
        assertThat(gates.framesOn(MAP)).containsExactly(
                new ObjectFrame(LEVER, InteractiveObjectFrame.PULLED_DOWN),
                new ObjectFrame(DOOR, InteractiveObjectFrame.OPEN));
        assertThat(gates.passagesOn(MAP)).containsExactly(new Passage(DOOR, true));

        first.received().clear();
        assertThat(scheduler.delays()).containsExactly(Duration.ofSeconds(30), Duration.ofSeconds(30));
        scheduler.runNext();
        scheduler.runNext();
        assertThat(first.received()).containsExactly(
                new GameNotification.PassagesChanged(List.of(DOOR), false),
                new GameNotification.InteractiveObjectChanged(DOOR, InteractiveObjectFrame.CLOSING, false),
                new GameNotification.InteractiveObjectChanged(LEVER, InteractiveObjectFrame.FULL, true));
        assertThat(isOpen(MAP, DOOR)).isFalse();
        assertThat(gates.framesOn(MAP)).isEmpty();
    }

    @Test
    void aDoorWithoutLeverOpensUnderTheFeet() {
        walk(friend, 385);
        assertThat(isOpen(MAP, STEPPED_DOOR)).isFalse();
        walk(friend, 400);
        assertThat(isOpen(MAP, STEPPED_DOOR)).isTrue();
    }

    @Test
    void nobodyWalksThroughAClosedDoor() {
        walk(friend, 401);
        List<PathStep> throughTheDoor = List.of(new PathStep(Orientation.NORTH_WEST, STEPPED_DOOR - 14));
        walk(leader, STEPPED_DOOR + 15);
        assertThat(move.startMovement(leader.id(), throughTheDoor)).isInstanceOf(MovementResult.Refused.class);
        walk(friend, 400);
        assertThat(isOpen(MAP, STEPPED_DOOR)).isTrue();
    }

    @Test
    void openingADoorOfAMazeShutsTheOthers() {
        gates.pull(new MapPosition(NEXT_MAP, 11));
        assertThat(isOpen(NEXT_MAP, 10)).isTrue();
        gates.pull(new MapPosition(NEXT_MAP, 21));
        assertThat(isOpen(NEXT_MAP, 20)).isTrue();
        assertThat(isOpen(NEXT_MAP, 10)).isFalse();
        assertThat(gates.passagesOn(NEXT_MAP)).as("drawn open, but shut")
                .contains(new Passage(10, false)).doesNotContain(new Passage(20, true));
    }

    @Test
    void aPlateMayAwaitAnItem() {
        MapPosition lever = new MapPosition(NEXT_MAP, 51);
        ground.put(new MapPosition(NEXT_MAP, 52), 363);
        gates.pull(lever);
        assertThat(isOpen(NEXT_MAP, 50)).as("not the right skin").isFalse();
        scheduler.runNext();
        ground.put(new MapPosition(NEXT_MAP, 52), LARVA_SKIN);
        gates.pull(lever);
        assertThat(isOpen(NEXT_MAP, 50)).isTrue();
    }
}
