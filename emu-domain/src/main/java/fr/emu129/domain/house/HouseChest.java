package fr.emu129.domain.house;

import java.util.Objects;

import fr.emu129.domain.world.MapPosition;

/** Un coffre d'une maison possédée ; son contenu se lit à part. */
public record HouseChest(long id, int houseId, MapPosition position, AccessCode code) {

    public HouseChest {
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(code, "code");
    }
}
