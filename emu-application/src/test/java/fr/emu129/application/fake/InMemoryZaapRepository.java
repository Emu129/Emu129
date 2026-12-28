package fr.emu129.application.fake;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import fr.emu129.application.port.out.ZaapRepository;
import fr.emu129.domain.world.Zaap;

public final class InMemoryZaapRepository implements ZaapRepository {

    private final Map<Integer, Zaap> zaaps = new TreeMap<>();
    private final Map<Integer, List<Integer>> oneWayLinks = new TreeMap<>();

    @Override
    public List<Zaap> findAll() {
        return List.copyOf(zaaps.values());
    }

    @Override
    public Optional<Zaap> findOnMap(int mapId) {
        return Optional.ofNullable(zaaps.get(mapId));
    }

    @Override
    public List<Zaap> findOneWayFrom(int mapId) {
        return oneWayLinks.getOrDefault(mapId, List.of()).stream().map(zaaps::get).toList();
    }

    @Override
    public int count() {
        return zaaps.size();
    }

    public void linkOneWay(int mapId, Integer... targetMapIds) {
        oneWayLinks.put(mapId, List.of(targetMapIds));
    }

    public void saveAll(Collection<Zaap> newZaaps) {
        newZaaps.forEach(zaap -> zaaps.put(zaap.mapId(), zaap));
    }
}
