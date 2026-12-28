package fr.emu129.application.service.world;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;

import fr.emu129.application.port.in.world.UseInteractiveObjectUseCase.ObjectFrame;
import fr.emu129.application.port.in.world.UseInteractiveObjectUseCase.Passage;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MazeRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.world.InteractiveObjectFrame;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.MazeDoor;

/**
 * Le labyrinthe du Dragon Cochon, comme en 1.29 : une porte se referme derrière le joueur, celle d'en face aussi, et les
 * deux autres s'ouvrent : il faut sans cesse changer de direction. Des quatre portes qui mènent au centre, une seule est
 * ouverte à la fois. Une salle garde toujours une issue.
 */
public final class MovingMaze {

    /** Le centre du labyrinthe, devant l'antre du Dragon Cochon. */
    static final int HEART = 9395;

    private final Map<Integer, List<MazeDoor>> doorsByMap;
    private final List<MazeDoor> heartDoors;
    private final PresenceRegistry presence;
    private final RandomGenerator random;
    private final Set<MazeDoor> open = new HashSet<>();

    public MovingMaze(MazeRepository mazes, PresenceRegistry presence, RandomGenerator random) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.random = Objects.requireNonNull(random, "random");
        List<MazeDoor> doors = mazes.findDoors();
        doorsByMap = doors.stream().collect(Collectors.groupingBy(MazeDoor::mapId));
        heartDoors = doors.stream().filter(MovingMaze::leadsToTheHeart).toList();
        doorsByMap.values().forEach(room -> chooseAmong(room.stream().filter(door -> !leadsToTheHeart(door)).toList())
                .ifPresent(open::add));
        chooseAmong(heartDoors).ifPresent(open::add);
    }

    /** Les portes de cette carte ; vide hors du labyrinthe. */
    synchronized List<Passage> passagesOn(int mapId) {
        return doorsOf(mapId).stream().map(door -> new Passage(door.cellId(), open.contains(door))).toList();
    }

    synchronized List<ObjectFrame> framesOn(int mapId) {
        return doorsOf(mapId).stream().filter(open::contains)
                .map(door -> new ObjectFrame(door.cellId(), InteractiveObjectFrame.OPEN)).toList();
    }

    /** La carte telle qu'on peut la parcourir, d'après ses portes. */
    public synchronized MapLayout withDoors(int mapId, MapLayout layout) {
        return layout.withPassages(doorsOf(mapId).stream()
                .collect(Collectors.toMap(MazeDoor::cellId, open::contains)));
    }

    /** Un joueur quitte une carte par cette sortie. */
    public synchronized void leftThrough(MapPosition exit) {
        doorsOf(exit.mapId()).stream().filter(door -> door.exitCellId() == exit.cellId()).findFirst()
                .ifPresent(this::turn);
    }

    private void turn(MazeDoor crossed) {
        change(crossed, false);
        if (leadsToTheHeart(crossed)) {
            chooseAmong(heartDoors.stream().filter(door -> !door.equals(crossed)).toList())
                    .ifPresent(door -> change(door, true));
        }
        keepAWayOut(crossed);
        doorsOf(crossed.targetMapId()).stream().filter(door -> !leadsToTheHeart(door))
                .forEach(door -> change(door, !door.side().facesOrIs(crossed.side())));
    }

    /** Qui reste dans la salle, ou y arrive par les dalles, doit pouvoir en sortir. */
    private void keepAWayOut(MazeDoor crossed) {
        List<MazeDoor> others = doorsOf(crossed.mapId()).stream()
                .filter(door -> !leadsToTheHeart(door) && !door.equals(crossed)).toList();
        if (others.stream().noneMatch(open::contains)) {
            chooseAmong(others).ifPresent(door -> change(door, true));
        }
    }

    private Optional<MazeDoor> chooseAmong(List<MazeDoor> doors) {
        return doors.isEmpty() ? Optional.empty() : Optional.of(doors.get(random.nextInt(doors.size())));
    }

    private static boolean leadsToTheHeart(MazeDoor door) {
        return door.targetMapId() == HEART;
    }

    private List<MazeDoor> doorsOf(int mapId) {
        return doorsByMap.getOrDefault(mapId, List.of());
    }

    /** Ouvre ou ferme la porte et le montre à ceux qui sont dans la salle. */
    private void change(MazeDoor door, boolean opened) {
        if (!(opened ? open.add(door) : open.remove(door))) {
            return;
        }
        InteractiveObjectFrame frame = opened ? InteractiveObjectFrame.OPENING : InteractiveObjectFrame.CLOSING;
        presence.playersOn(door.mapId()).forEach(player -> {
            player.connection().notify(new GameNotification.PassagesChanged(List.of(door.cellId()), opened));
            player.connection().notify(new GameNotification.InteractiveObjectChanged(door.cellId(), frame, false));
        });
    }
}
