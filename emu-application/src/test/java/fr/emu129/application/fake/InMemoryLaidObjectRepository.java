package fr.emu129.application.fake;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import fr.emu129.application.port.out.LaidObjectRepository;
import fr.emu129.domain.mount.LaidObject;

public final class InMemoryLaidObjectRepository implements LaidObjectRepository {

    private final Map<Integer, Map<Integer, LaidObject>> parks = new HashMap<>();

    @Override
    public List<LaidObject> findIn(int parkMapId) {
        return List.copyOf(parks.getOrDefault(parkMapId, Map.of()).values());
    }

    @Override
    public void save(int parkMapId, LaidObject object) {
        parks.computeIfAbsent(parkMapId, id -> new TreeMap<>()).put(object.cellId(), object);
    }

    @Override
    public void delete(int parkMapId, int cellId) {
        parks.getOrDefault(parkMapId, new TreeMap<>()).remove(cellId);
    }
}
