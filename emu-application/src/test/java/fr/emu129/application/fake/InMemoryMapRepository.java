package fr.emu129.application.fake;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.TreeMap;

import fr.emu129.application.port.out.MapRepository;
import fr.emu129.domain.fight.FightPlaces;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCapabilities;
import fr.emu129.domain.world.MapPlace;

public final class InMemoryMapRepository implements MapRepository {

    private final Map<Integer, GameMap> maps = new TreeMap<>();
    private final Map<Integer, String[]> zones = new HashMap<>();
    private final Map<Integer, FightPlaces> fightPlaces = new HashMap<>();
    private final Map<Integer, MapCapabilities> capabilities = new HashMap<>();
    private final Map<Integer, Integer> areas = new HashMap<>();
    private int updateCalls;

    @Override
    public Optional<GameMap> findById(int mapId) {
        return Optional.ofNullable(maps.get(mapId));
    }

    @Override
    public int count() {
        return maps.size();
    }

    /** Pour préparer un test : ajoute ou remplace des cartes. */
    public void saveAll(Collection<GameMap> newMaps) {
        newMaps.forEach(map -> maps.put(map.id(), map));
    }

    /** Pour préparer un test : range une carte dans une sous-zone, une zone et une super-zone. */
    public void place(int mapId, String subArea, String area, String superArea) {
        zones.put(mapId, new String[] {subArea, area, superArea});
    }

    /** Pour préparer un test : retire des cartes. */
    public void remove(int mapId) {
        maps.remove(mapId);
    }

    @Override
    public void updateAll(Collection<GameMap> updated) {
        updateCalls++;
        updated.forEach(map -> maps.put(map.id(), map));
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
    public Optional<MapPlace> findPlace(int mapId) {
        return findById(mapId).map(this::placeOf);
    }

    /** Pour préparer un test : la carte appartient à cette zone. */
    public void moveToArea(int mapId, int areaId) {
        areas.put(mapId, areaId);
    }

    /** Sans autre précision, une carte connue est à Amakna, la zone 0. */
    @Override
    public OptionalInt findAreaId(int mapId) {
        return maps.containsKey(mapId) ? OptionalInt.of(areas.getOrDefault(mapId, 0)) : OptionalInt.empty();
    }

    @Override
    public List<MapPlace> findPlacesAt(int x, int y) {
        return findByCoordinates(x, y).stream().map(this::placeOf).toList();
    }

    @Override
    public Optional<FightPlaces> findFightPlaces(int mapId) {
        return Optional.ofNullable(fightPlaces.get(mapId));
    }

    @Override
    public void saveFightPlaces(int mapId, FightPlaces places) {
        if (places.challengers().isEmpty() && places.defenders().isEmpty()) {
            fightPlaces.remove(mapId);
        } else {
            fightPlaces.put(mapId, places);
        }
    }

    @Override
    public MapCapabilities findCapabilities(int mapId) {
        return capabilities.getOrDefault(mapId, MapCapabilities.NONE);
    }

    /** Pour préparer un test : ce que la carte interdit. */
    public void restrict(int mapId, MapCapabilities restrictions) {
        capabilities.put(mapId, restrictions);
    }

    /** Pour préparer un test : cellules de placement des combats d'une carte. */
    public void placeFights(int mapId, FightPlaces places) {
        fightPlaces.put(mapId, places);
    }

    private MapPlace placeOf(GameMap map) {
        String[] names = zones.getOrDefault(map.id(), new String[] {"Le village", "Amakna", "Continent Amaknien"});
        return new MapPlace(map, names[0], names[1], names[2]);
    }

    public int updateCalls() {
        return updateCalls;
    }
}
