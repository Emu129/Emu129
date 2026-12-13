package fr.emu129.domain.world;

/**
 * Une cellule de carte, telle que décrite par les données du client.
 *
 * @param interactiveObject objet interactif posé sur la cellule (porte, zaap, ressource), -1 si aucun
 */
public record MapCell(int id, boolean walkable, boolean blocksLineOfSight, int interactiveObject) {

    public static final int NO_OBJECT = -1;

    public boolean hasInteractiveObject() {
        return interactiveObject != NO_OBJECT;
    }
}
