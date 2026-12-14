package fr.emu129.domain.npc;

import java.util.Objects;

import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.world.Orientation;

/** Place fixe d'un personnage non joueur sur une carte. */
public record NpcSpawn(int templateId, MapPosition position, Orientation orientation) {

    public NpcSpawn {
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(orientation, "orientation");
    }
}
