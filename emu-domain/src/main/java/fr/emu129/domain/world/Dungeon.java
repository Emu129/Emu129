package fr.emu129.domain.world;

import java.util.Objects;
import java.util.OptionalInt;

import fr.emu129.domain.character.MapPosition;

/**
 * Donjon : son gardien se tient sur la carte d'entrée et fait entrer dans la première salle.
 *
 * @param keyItemId la clef que le gardien demandera ; pas encore exigée
 */
public record Dungeon(int id, String name, OptionalInt keyItemId, int entranceMapId, MapPosition firstRoom) {

    public Dungeon {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(keyItemId, "keyItemId");
        Objects.requireNonNull(firstRoom, "firstRoom");
    }
}
