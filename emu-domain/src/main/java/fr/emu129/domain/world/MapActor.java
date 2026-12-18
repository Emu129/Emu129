package fr.emu129.domain.world;

import java.util.Objects;
import java.util.OptionalInt;

import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.item.Accessories;

/**
 * Un personnage tel que les autres le voient sur la carte : qui il est, sur quelle cellule, tourné vers où,
 * ce qu'il porte de visible et la race de la dragodinde qu'il chevauche (vide s'il est à pied).
 */
public record MapActor(PlayerCharacter character, Orientation orientation, Accessories accessories,
                       OptionalInt mount) {

    public MapActor {
        Objects.requireNonNull(character, "character");
        Objects.requireNonNull(orientation, "orientation");
        Objects.requireNonNull(accessories, "accessories");
        Objects.requireNonNull(mount, "mount");
    }

    public MapActor(PlayerCharacter character, Orientation orientation, Accessories accessories) {
        this(character, orientation, accessories, OptionalInt.empty());
    }

    public MapActor(PlayerCharacter character, Orientation orientation) {
        this(character, orientation, Accessories.NONE);
    }

    public int cellId() {
        return character.position().cellId();
    }
}
