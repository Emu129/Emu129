package fr.emu129.application.port.out;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.world.Teleporter;

/** Cellules qui changent le joueur de carte, stockées dans la base monde. */
public interface TeleporterRepository {

    Optional<Teleporter> findAt(MapPosition location);

    List<Teleporter> findOnMap(int mapId);

    int count();

    void saveAll(Collection<Teleporter> teleporters);
}
