package fr.emu129.application.port.out;

import java.util.List;
import java.util.Optional;

import fr.emu129.domain.world.Zaapi;

/** Zaapis de la base monde. */
public interface ZaapiRepository {

    /** Tous les zaapis de la cité où se trouve cette carte. */
    List<Zaapi> findInCityOf(int mapId);

    Optional<Zaapi> findOnMap(int mapId);
}
