package fr.emu129.application.port.out;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import fr.emu129.domain.world.Zaap;

/** Zaaps de la base monde. */
public interface ZaapRepository {

    List<Zaap> findAll();

    Optional<Zaap> findOnMap(int mapId);

    int count();

    void saveAll(Collection<Zaap> zaaps);
}
