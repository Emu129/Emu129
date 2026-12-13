package fr.emu129.application.port.out;

import java.util.Collection;
import java.util.Optional;

import fr.emu129.domain.world.GameMap;

/** Cartes du monde, stockées dans la base monde. */
public interface MapRepository {

    Optional<GameMap> findById(int mapId);

    int count();

    void saveAll(Collection<GameMap> maps);
}
