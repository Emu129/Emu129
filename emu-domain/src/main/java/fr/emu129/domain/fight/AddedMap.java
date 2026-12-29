package fr.emu129.domain.fight;

import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.world.MapCapabilities;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPlace;

/**
 * Une carte qu'un module ajoute au jeu, ou redessine s'il reprend le numéro d'une carte existante. Le client en a le
 * fichier sous la version donnée.
 *
 * @param areaId      zone de la carte, dans les textes du client
 * @param fightPlaces cellules de placement des combats ; vide si on ne s'y bat pas
 */
public record AddedMap(MapPlace place, int areaId, MapCapabilities capabilities, Optional<FightPlaces> fightPlaces) {

    public AddedMap {
        Objects.requireNonNull(place, "place");
        Objects.requireNonNull(capabilities, "capabilities");
        Objects.requireNonNull(fightPlaces, "fightPlaces");
    }

    public int id() {
        return place.map().id();
    }

    public MapCoordinates coordinates() {
        return place.map().coordinates();
    }
}
