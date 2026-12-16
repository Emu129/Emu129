package fr.emu129.application.port.out;

import java.util.List;
import java.util.Optional;

import fr.emu129.domain.world.Dungeon;
import fr.emu129.domain.world.DungeonRoom;

/** Donjons et salles de donjon, stockés dans la base monde. */
public interface DungeonRepository {

    /** Tous les donjons, par nom. */
    List<Dungeon> findAll();

    /** La salle de donjon de cette carte ; vide si la carte n'en est pas une. */
    Optional<DungeonRoom> findRoom(int mapId);
}
