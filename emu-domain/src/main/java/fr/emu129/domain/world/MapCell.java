package fr.emu129.domain.world;

/**
 * Une cellule de carte, telle que décrite par les données du client.
 *
 * @param lineOfSight       la vue passe au travers (sol, trou) ; fausse pour un mur, un arbre, un rocher
 * @param interactiveObject objet interactif posé sur la cellule (porte, zaap, ressource), -1 si aucun
 */
public record MapCell(int id, boolean walkable, boolean lineOfSight, int interactiveObject) {

    public static final int NO_OBJECT = -1;

    public boolean hasInteractiveObject() {
        return interactiveObject != NO_OBJECT;
    }
}
