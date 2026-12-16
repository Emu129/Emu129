package fr.emu129.domain.world;

import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.character.MapPosition;

/**
 * La porte d'une maison posée sur une carte.
 *
 * @param door   carte et cellule de la porte
 * @param inside où l'on arrive en entrant ; vide tant que l'intérieur n'est pas relié au reste du monde
 */
public record HouseDoor(MapPosition door, int houseId, Optional<MapPosition> inside) {

    public HouseDoor {
        Objects.requireNonNull(door, "door");
        Objects.requireNonNull(inside, "inside");
    }
}
