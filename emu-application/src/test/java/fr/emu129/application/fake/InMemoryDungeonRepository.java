package fr.emu129.application.fake;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import fr.emu129.application.port.out.DungeonRepository;
import fr.emu129.domain.world.Dungeon;
import fr.emu129.domain.world.DungeonRoom;

public final class InMemoryDungeonRepository implements DungeonRepository {

    private final List<Dungeon> dungeons = new ArrayList<>();
    private final Map<Integer, DungeonRoom> rooms = new HashMap<>();

    /** Pour préparer un test : ajoute un donjon. */
    public InMemoryDungeonRepository save(Dungeon dungeon) {
        dungeons.add(dungeon);
        return this;
    }

    /** Pour préparer un test : ajoute une salle. */
    public InMemoryDungeonRepository save(DungeonRoom room) {
        rooms.put(room.mapId(), room);
        return this;
    }

    @Override
    public List<Dungeon> findAll() {
        return dungeons.stream().sorted(Comparator.comparing(Dungeon::name).thenComparing(Dungeon::id)).toList();
    }

    @Override
    public Optional<DungeonRoom> findRoom(int mapId) {
        return Optional.ofNullable(rooms.get(mapId));
    }

    @Override
    public boolean isInDungeon(int mapId) {
        return rooms.containsKey(mapId);
    }
}
