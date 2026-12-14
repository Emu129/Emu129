package fr.emu129.domain.world;

import java.util.Objects;

import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.item.Accessories;

/**
 * Un personnage tel que les autres le voient sur la carte : qui il est, sur quelle cellule, tourné vers où,
 * et ce qu'il porte de visible.
 */
public record MapActor(PlayerCharacter character, Orientation orientation, Accessories accessories) {

    public MapActor {
        Objects.requireNonNull(character, "character");
        Objects.requireNonNull(orientation, "orientation");
        Objects.requireNonNull(accessories, "accessories");
    }

    public MapActor(PlayerCharacter character, Orientation orientation) {
        this(character, orientation, Accessories.NONE);
    }

    public int cellId() {
        return character.position().cellId();
    }
}
