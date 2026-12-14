package fr.emu129.domain.npc;

import java.util.Objects;

import fr.emu129.domain.world.Orientation;

/**
 * Personnage non joueur présent sur une carte.
 *
 * @param actorId identifiant négatif, propre à la carte, qui le distingue des joueurs
 */
public record Npc(int actorId, NpcTemplate template, int cellId, Orientation orientation) {

    public Npc {
        Objects.requireNonNull(template, "template");
        Objects.requireNonNull(orientation, "orientation");
        if (actorId >= 0) {
            throw new IllegalArgumentException("Non-player actors have negative ids");
        }
    }
}
