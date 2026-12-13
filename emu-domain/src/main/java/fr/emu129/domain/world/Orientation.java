package fr.emu129.domain.world;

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

    public int id() {
        return ordinal();
    }
}
