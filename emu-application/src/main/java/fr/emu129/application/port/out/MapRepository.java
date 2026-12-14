package fr.emu129.application.port.out;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import fr.emu129.domain.world.GameMap;

/** Cartes du monde, stockées dans la base monde. */
public interface MapRepository {

    Optional<GameMap> findById(int mapId);

    int count();

    /** Cartes placées à ces coordonnées du monde (plusieurs zones peuvent les partager). */
    List<GameMap> findByCoordinates(int x, int y);

    /** Toutes les cartes : réservé au démarrage (synchronisation avec le client). */
    List<GameMap> findAll();

    void saveAll(Collection<GameMap> maps);

    void deleteAll(Collection<Integer> mapIds);
}
