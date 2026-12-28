package fr.emu129.domain.world;

/** Position d'un personnage : une carte et une cellule de cette carte. */
public record MapPosition(int mapId, int cellId) {

    public MapPosition {
        if (mapId < 0 || cellId < 0) {
            throw new IllegalArgumentException("Invalid position: " + mapId + "/" + cellId);
        }
    }
}
