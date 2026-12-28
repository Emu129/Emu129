package fr.emu129.application.port.out;

import java.util.List;
import java.util.Optional;

import fr.emu129.domain.world.Zaap;

/** Zaaps de la base monde. */
public interface ZaapRepository {

    List<Zaap> findAll();

    Optional<Zaap> findOnMap(int mapId);

    /** Les zaaps où mène celui de cette carte sans retour possible, quelle que soit leur super-zone. */
    List<Zaap> findOneWayFrom(int mapId);

    int count();
}
