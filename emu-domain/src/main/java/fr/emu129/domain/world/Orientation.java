package fr.emu129.domain.world;

import java.util.Optional;

/** Les huit directions dans lesquelles un personnage peut regarder, numérotées comme le client. */
public enum Orientation {
    EAST,
    SOUTH_EAST,
    SOUTH,
    SOUTH_WEST,
    WEST,
    NORTH_WEST,
    NORTH,
    NORTH_EAST;

    /** Direction d'un personnage qui vient d'apparaître. */
    public static final Orientation DEFAULT = SOUTH_EAST;

    private static final int DIRECTIONS = 8;

    public int id() {
        return ordinal();
    }

    public static Optional<Orientation> fromId(int id) {
        return id >= 0 && id < DIRECTIONS ? Optional.of(values()[id]) : Optional.empty();
    }

    /**
     * Cellule voisine dans cette direction, sur une carte de cette largeur. Les cellules sont numérotées
     * en losange : une ligne de {@code width} cellules, puis une ligne décalée de {@code width - 1}.
     */
    public int neighbourOf(int cellId, int width) {
        return switch (this) {
            case EAST -> cellId + 1;
            case SOUTH_EAST -> cellId + width;
            case SOUTH -> cellId + width * 2 - 1;
            case SOUTH_WEST -> cellId + width - 1;
            case WEST -> cellId - 1;
            case NORTH_WEST -> cellId - width;
            case NORTH -> cellId - (width * 2 - 1);
            case NORTH_EAST -> cellId - width + 1;
        };
    }
}
