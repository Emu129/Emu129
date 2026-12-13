package fr.emu129.domain.world;

/** Position d'une carte dans le monde, et la sous-zone à laquelle elle appartient. */
public record MapCoordinates(int x, int y, int subAreaId) {

    public static final MapCoordinates UNKNOWN = new MapCoordinates(0, 0, 0);
}
