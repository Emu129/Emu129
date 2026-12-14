package fr.emu129.application.fake;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import fr.emu129.application.port.out.MapRepository;
import fr.emu129.domain.world.GameMap;

public final class InMemoryMapRepository implements MapRepository {

    private final Map<Integer, GameMap> maps = new TreeMap<>();
    private int saveCalls;

    @Override
    public Optional<GameMap> findById(int mapId) {
        return Optional.ofNullable(maps.get(mapId));
    }

    @Override
    public int count() {
        return maps.size();
    }

    @Override
    public void saveAll(Collection<GameMap> newMaps) {
        saveCalls++;
        newMaps.forEach(map -> maps.put(map.id(), map));
    }

    @Override
    public List<GameMap> findByCoordinates(int x, int y) {
        return maps.values().stream()
                .filter(map -> map.coordinates().x() == x && map.coordinates().y() == y)
                .toList();
    }

    @Override
    public List<GameMap> findAll() {
        return List.copyOf(maps.values());
    }

    @Override
    public void deleteAll(Collection<Integer> mapIds) {
        mapIds.forEach(maps::remove);
    }

    public int saveCalls() {
        return saveCalls;
    }
}
