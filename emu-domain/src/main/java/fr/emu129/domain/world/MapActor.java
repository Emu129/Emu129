package fr.emu129.domain.world;

import java.util.Objects;

import fr.emu129.domain.character.PlayerCharacter;

/** Un personnage tel que les autres le voient sur la carte : qui il est, sur quelle cellule, tourné vers où. */
public record MapActor(PlayerCharacter character, Orientation orientation) {

    public MapActor {
        Objects.requireNonNull(character, "character");
        Objects.requireNonNull(orientation, "orientation");
    }

    public int cellId() {
        return character.position().cellId();
    }
}
