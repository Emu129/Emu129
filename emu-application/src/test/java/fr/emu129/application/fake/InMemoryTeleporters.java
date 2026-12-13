package fr.emu129.application.fake;

import java.util.Collection;
import java.util.HashMap;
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
    public int count() {
        return teleporters.size();
    }

    @Override
    public void saveAll(Collection<Teleporter> newTeleporters) {
        newTeleporters.forEach(teleporter -> teleporters.put(teleporter.location(), teleporter));
    }
}
