package fr.emu129.application.port.out;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

import fr.emu129.domain.fight.FightPlaces;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCapabilities;
import fr.emu129.domain.world.MapPlace;

/** Cartes du monde, stockées dans la base monde. */
public interface MapRepository {

    Optional<GameMap> findById(int mapId);

    int count();

    /** Cartes placées à ces coordonnées du monde (plusieurs zones peuvent les partager). */
    List<GameMap> findByCoordinates(int x, int y);

    /** Toutes les cartes : réservé au démarrage (synchronisation avec le client). */
    List<GameMap> findAll();

    /** Remplace la version, la clé et les cellules de cartes existantes (alignement sur le client). */
    void updateAll(Collection<GameMap> maps);

    /** La carte et les zones auxquelles elle appartient. */
    Optional<MapPlace> findPlace(int mapId);

    /** Numéro de la zone de la carte (Amakna, Bonta…), celui des fichiers du client ; vide si elle n'existe pas. */
    OptionalInt findAreaId(int mapId);

    /** Cartes placées à ces coordonnées, avec leurs zones : Incarnam et Amakna ont chacune un 0,0. */
    List<MapPlace> findPlacesAt(int x, int y);

    /** Cellules de placement des combats de la carte ; vide si la base n'en a pas pour elle. */
    Optional<FightPlaces> findFightPlaces(int mapId);

    /** Remplace les cellules de placement de la carte ; sans aucune cellule, la carte n'en a plus. */
    void saveFightPlaces(int mapId, FightPlaces places);

    /** Ce que la carte interdit (téléportation…) ; rien si la base ne dit rien d'elle. */
    MapCapabilities findCapabilities(int mapId);
}
