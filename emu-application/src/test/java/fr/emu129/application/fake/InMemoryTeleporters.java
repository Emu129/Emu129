package fr.emu129.application.fake;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import fr.emu129.application.port.out.TeleporterRepository;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.world.Teleporter;

public final class InMemoryTeleporters implements TeleporterRepository {

    private final Map<MapPosition, Teleporter> teleporters = new HashMap<>();

    @Override
    public Optional<Teleporter> findAt(MapPosition location) {
        return Optional.ofNullable(teleporters.get(location));
    }

    @Override
    public List<Teleporter> findOnMap(int mapId) {
        return teleporters.values().stream().filter(teleporter -> teleporter.location().mapId() == mapId).toList();
    }

    @Override
    public int count() {
        return teleporters.size();
    }

    @Override
    public void save(Teleporter teleporter) {
        teleporters.put(teleporter.location(), teleporter);
    }

    @Override
    public void remove(MapPosition location) {
        teleporters.remove(location);
    }

    public void saveAll(Collection<Teleporter> newTeleporters) {
        newTeleporters.forEach(teleporter -> teleporters.put(teleporter.location(), teleporter));
    }
}
