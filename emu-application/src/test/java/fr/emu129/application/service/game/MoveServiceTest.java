package fr.emu129.application.service.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryMountRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemoryTeleporters;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.game.MovementResult;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.mount.Mount;
import fr.emu129.domain.mount.MountId;
import fr.emu129.domain.mount.MountModel;
import fr.emu129.domain.mount.MountPlace;
import fr.emu129.domain.scene.PlayerArrivedOnCell;
import fr.emu129.domain.scene.PlayerEnteredMap;
import fr.emu129.domain.scene.Teleporter;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;
import fr.emu129.domain.world.PathStep;

class MoveServiceTest {

    private static final int MAP_ID = 7411;
    private static final int NEXT_MAP_ID = 7412;
    private static final String WALKABLE = "HhGaeaaaaa";

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryTeleporters teleporters = new InMemoryTeleporters();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final TestClock clock = new TestClock();
    private final Lives lives = new Lives(characters, presence, clock);
    private final RecordingEventPublisher events = new RecordingEventPublisher();
    private final InMemoryInventoryRepository inventoryRepository = new InMemoryInventoryRepository();
    private final InMemoryMountRepository mounts = new InMemoryMountRepository();
    private final Inventories inventories = new Inventories(inventoryRepository, characters, presence,
            new FixedExperience(), lives, mounts);
    private final EnterGameService enterGame = new EnterGameService(maps,
            inventories, presence, events,
            characters, new MapPosition(MAP_ID, 311));
    private final MoveService move = new MoveService(presence, maps, teleporters, characters, events, lives,
            inventories);
    private final RecordingConnection walker = new RecordingConnection();
    private final RecordingConnection watcher = new RecordingConnection();
    private final RecordingConnection farAway = new RecordingConnection();
    private final PlayerCharacter walkerCharacter;

    MoveServiceTest() {
        maps.saveAll(List.of(map(MAP_ID), map(NEXT_MAP_ID)));
        teleporters.saveAll(List.of(new Teleporter(new MapPosition(MAP_ID, 103), new MapPosition(NEXT_MAP_ID, 300))));
        walkerCharacter = character("Marcheur", MAP_ID);
        enterGame.enterGame(walkerCharacter, walker);
        enterGame.enterGame(character("Badaud", MAP_ID), watcher);
        enterGame.enterGame(character("Voisin", NEXT_MAP_ID), farAway);
        walker.received().clear();
        watcher.received().clear();
        farAway.received().clear();
    }

    private static GameMap map(int id) {
        return new GameMap(id, "v", "", 15, 17, MapCoordinates.UNKNOWN, WALKABLE.repeat(479));
    }

    private PlayerCharacter character(String name, int mapId) {
        return characters.add(new CharacterDraft(new AccountId(1), new CharacterName(name), Breed.IOP, Gender.MALE,
                new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO, new MapPosition(mapId, 100)));
    }

    @Test
    void aLimitCutsTheWalkShort() {
        move.limitWith((player, layout, path) -> path.stoppedAt(115, layout).orElseThrow());

        assertThat(move.startMovement(walkerCharacter.id(), List.of(new PathStep(Orientation.SOUTH_EAST, 130))))
                .isInstanceOfSatisfying(MovementResult.Started.class,
                        started -> assertThat(started.path().destination()).isEqualTo(115));
        assertThat(move.finishMovement(walkerCharacter.id())).isEqualTo(new MovementResult.Arrived(115));
    }

    @Test
    void movementIsAnnouncedToTheMapThenSavedOnArrival() {
        MovementResult started = move.startMovement(walkerCharacter.id(),
                List.of(new PathStep(Orientation.SOUTH_EAST, 130)));

        assertThat(started).isInstanceOf(MovementResult.Started.class);
        assertThat(walker.received()).singleElement().isInstanceOf(MapNotification.PlayerMoving.class);
        assertThat(watcher.received()).singleElement().isInstanceOf(MapNotification.PlayerMoving.class);
        assertThat(farAway.received()).isEmpty();

        assertThat(move.finishMovement(walkerCharacter.id())).isEqualTo(new MovementResult.Arrived(130));
        assertThat(characters.savedPosition(walkerCharacter.id())).contains(new MapPosition(MAP_ID, 130));
        assertThat(presence.find(walkerCharacter.id()).orElseThrow().orientation()).isEqualTo(Orientation.SOUTH_EAST);
        assertThat(events.published()).last().isInstanceOf(PlayerArrivedOnCell.class);
        assertThat(move.finishMovement(walkerCharacter.id())).isEqualTo(new MovementResult.NothingInProgress());
    }

    @Test
    void aWatcherSeesEveryStepAndMaySendElsewhere() {
        List<List<Integer>> seen = new ArrayList<>();
        move.watchStepsWith(mapId -> Optional.of((player, cells) -> {
            seen.add(cells);
            return cells.contains(130) ? Optional.of(new MapPosition(MAP_ID, 200)) : Optional.empty();
        }));
        move.startMovement(walkerCharacter.id(), List.of(new PathStep(Orientation.SOUTH_EAST, 130)));

        assertThat(move.finishMovement(walkerCharacter.id())).isInstanceOfSatisfying(MovementResult.ChangedMap.class,
                changed -> assertThat(changed.cellId()).isEqualTo(200));

        assertThat(seen).singleElement().satisfies(cells -> assertThat(cells).endsWith(130));
        assertThat(characters.savedPosition(walkerCharacter.id())).contains(new MapPosition(MAP_ID, 200));
    }

    @Test
    void walkingToAnInteractiveObjectStopsInFrontOfIt() {
        StringBuilder cells = new StringBuilder(WALKABLE.repeat(479));
        // Une poubelle praticable (objet interactif) sur la cellule 105.
        cells.replace(1050, 1060, "HhGaeaacbs");
        maps.saveAll(List.of(new GameMap(MAP_ID, "v", "", 15, 17, MapCoordinates.UNKNOWN, cells.toString())));

        assertThat(move.startMovement(walkerCharacter.id(), List.of(new PathStep(Orientation.EAST, 105))))
                .isInstanceOfSatisfying(MovementResult.Started.class, started ->
                        assertThat(started.path().destination()).isEqualTo(104));
        assertThat(move.finishMovement(walkerCharacter.id())).isEqualTo(new MovementResult.Arrived(104));
        assertThat(move.startMovement(walkerCharacter.id(), List.of(new PathStep(Orientation.EAST, 105))))
                .as("already in front of it").isInstanceOf(MovementResult.Refused.class);
    }

    @Test
    void invalidPathIsRefused() {
        assertThat(move.startMovement(walkerCharacter.id(), List.of(new PathStep(Orientation.EAST, 99))))
                .isInstanceOf(MovementResult.Refused.class);
        assertThat(watcher.received()).isEmpty();
    }

    @Test
    void interruptedMovementStopsOnTheReachedCellOnlyIfItIsOnThePath() {
        move.startMovement(walkerCharacter.id(), List.of(new PathStep(Orientation.EAST, 105)));
        assertThat(move.interruptMovement(walkerCharacter.id(), 102)).isEqualTo(new MovementResult.Arrived(102));

        move.startMovement(walkerCharacter.id(), List.of(new PathStep(Orientation.EAST, 105)));
        assertThat(move.interruptMovement(walkerCharacter.id(), 400)).isEqualTo(new MovementResult.Arrived(102));
    }

    @Test
    void stoppingOnATeleporterChangesMap() {
        move.startMovement(walkerCharacter.id(), List.of(new PathStep(Orientation.EAST, 103)));
        watcher.received().clear();

        MovementResult result = move.finishMovement(walkerCharacter.id());

        assertThat(result).isEqualTo(new MovementResult.ChangedMap(map(NEXT_MAP_ID), 300));
        assertThat(watcher.received()).containsExactly(new MapNotification.PlayerDisappeared(walkerCharacter.id()));
        assertThat(farAway.received()).singleElement().isInstanceOf(MapNotification.PlayerAppeared.class);
        assertThat(presence.playersOn(NEXT_MAP_ID)).hasSize(2);
        assertThat(characters.savedPosition(walkerCharacter.id())).contains(new MapPosition(NEXT_MAP_ID, 300));
        assertThat(events.published()).last().isInstanceOf(PlayerEnteredMap.class);
    }

    @Test
    void aClosedPassageKeepsThePlayerOnTheMap() {
        move.guardPassagesWith((id, from, to) -> !from.equals(new MapPosition(MAP_ID, 103))
                || !to.equals(new MapPosition(NEXT_MAP_ID, 300)));
        move.startMovement(walkerCharacter.id(), List.of(new PathStep(Orientation.EAST, 103)));

        assertThat(move.finishMovement(walkerCharacter.id())).isNotInstanceOf(MovementResult.ChangedMap.class);
        assertThat(presence.find(walkerCharacter.id()).orElseThrow().mapId()).isEqualTo(MAP_ID);
    }

    @Test
    void aTollIsTakenFromThePlayerWhoPassesAndStopsTheOthers() {
        ItemTemplate nut = new ItemTemplate(997, "Noix de Kokoko", 15, ItemSuperType.RESOURCE, 1, 1, 1, List.of());
        ItemTemplate key = new ItemTemplate(961, "Clé Wabbit", 15, ItemSuperType.RESOURCE, 1, 1, 1, List.of());
        teleporters.save(new Teleporter(new MapPosition(MAP_ID, 103), new MapPosition(NEXT_MAP_ID, 300), List.of(
                new Teleporter.Toll(961, "Clé Wabbit", 1, false), new Teleporter.Toll(997, "Noix de Kokoko", 2, true))));
        inventoryRepository.add(walkerCharacter.id(), new ItemDraft(nut, 3, Optional.empty(), List.of()));

        move.startMovement(walkerCharacter.id(), List.of(new PathStep(Orientation.EAST, 103)));
        assertThat(move.finishMovement(walkerCharacter.id())).isEqualTo(new MovementResult.Arrived(103));
        assertThat(walker.received()).contains(new ChatNotification.Information(
                "Pour passer par ici, il vous faut : 1 Clé Wabbit, 2 Noix de Kokoko."));
        assertThat(inventories.of(walkerCharacter.id()).carried(997)).isEqualTo(3);

        inventoryRepository.add(walkerCharacter.id(), new ItemDraft(key, 1, Optional.empty(), List.of()));
        move.startMovement(walkerCharacter.id(), List.of(new PathStep(Orientation.WEST, 102)));
        move.finishMovement(walkerCharacter.id());
        move.startMovement(walkerCharacter.id(), List.of(new PathStep(Orientation.EAST, 103)));
        assertThat(move.finishMovement(walkerCharacter.id())).isInstanceOf(MovementResult.ChangedMap.class);
        assertThat(inventories.of(walkerCharacter.id()).carried(997)).isEqualTo(1);
        assertThat(inventories.of(walkerCharacter.id()).carried(961)).isEqualTo(1);
    }

    @Test
    void anOverloadedCharacterCannotMove() {
        ItemTemplate anvil = new ItemTemplate(1, "Enclume", 15, ItemSuperType.RESOURCE, 1, 1001, 1, List.of());
        inventoryRepository.add(walkerCharacter.id(), new ItemDraft(anvil, 1, Optional.empty(), List.of()));

        assertThat(move.startMovement(walkerCharacter.id(), List.of(new PathStep(Orientation.SOUTH_EAST, 130))))
                .isEqualTo(new MovementResult.Overloaded(1001, 1000));
        assertThat(watcher.received()).isEmpty();
    }

    @Test
    void theStrengthOfTheRiddenMountHelpsToCarry() {
        ItemTemplate anvil = new ItemTemplate(1, "Enclume", 15, ItemSuperType.RESOURCE, 1, 1001, 1, List.of());
        inventoryRepository.add(walkerCharacter.id(), new ItemDraft(anvil, 1, Optional.empty(), List.of()));
        MountModel strong = new MountModel(1, "Dragodinde", 7001, List.of(new ItemEffect(118, 10, 10)));
        mounts.update(new Mount(new MountId(1), walkerCharacter.id(), strong, "Costaud", Gender.MALE, 100, 0,
                MountPlace.EQUIPPED, OptionalInt.empty(), true));

        assertThat(move.startMovement(walkerCharacter.id(), List.of(new PathStep(Orientation.SOUTH_EAST, 130))))
                .isInstanceOf(MovementResult.Started.class);
    }
}
