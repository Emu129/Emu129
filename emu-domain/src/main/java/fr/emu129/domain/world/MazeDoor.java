package fr.emu129.domain.world;

import java.util.Objects;

/**
 * Une porte du labyrinthe du Dragon Cochon : elle ferme un côté d'une salle.
 *
 * @param exitCellId  la sortie de carte que cache la porte
 * @param targetMapId la salle où mène cette sortie
 */
public record MazeDoor(int mapId, Side side, int cellId, int exitCellId, int targetMapId) {

    public MazeDoor {
        Objects.requireNonNull(side, "side");
    }

    /** Côté de la salle. */
    public enum Side {
        TOP, RIGHT, BOTTOM, LEFT;

        /** Vrai si ces deux côtés sont le même ou se font face. */
        public boolean facesOrIs(Side other) {
            return this == other || (ordinal() + 2) % values().length == other.ordinal();
        }
    }
}
