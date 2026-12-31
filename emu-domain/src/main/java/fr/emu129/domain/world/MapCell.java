package fr.emu129.domain.world;

/**
 * Une cellule de carte, telle que décrite par les données du client.
 *
 * @param lineOfSight       la vue passe au travers (sol, trou) ; fausse pour un mur, un arbre, un rocher
 * @param interactiveObject objet interactif posé sur la cellule (porte, zaap, ressource), -1 si aucun
 * @param active            fausse pour une cellule hors du dessin de la carte
 * @param movement          type de déplacement du client (0 obstacle, 1 eau ou décor, 2 sortie de carte,
 *                          4 sol ordinaire, 5 enclos, 6 et 7 chemins, ponts…)
 */
public record MapCell(int id, boolean walkable, boolean lineOfSight, int interactiveObject, boolean active,
                      int movement) {

    public static final int NO_OBJECT = -1;

    /** Plus petit type de déplacement d'un sol où un groupe de monstres peut se tenir. */
    private static final int FIRST_GROUND_MOVEMENT = 3;

    /** Plus petit type de déplacement d'une cellule où l'on peut se battre. */
    private static final int FIRST_FIGHT_MOVEMENT = 2;

    /** Type de déplacement du sol d'un enclos de dragodindes. */
    private static final int PADDOCK_MOVEMENT = 5;

    /** Vrai pour le sol d'un enclos : les dragodindes en liberté n'en sortent pas. */
    public boolean isPaddock() {
        return movement == PADDOCK_MOVEMENT;
    }

    /**
     * Vrai si un groupe de monstres peut apparaître ou s'arrêter ici : un vrai sol de la carte. Les cellules
     * de type 1 (dans l'eau d'un lac, sur un décor) et 2 (les sorties en bord de carte) sont exclues, même si
     * le client les dit « praticables ».
     */
    public boolean holdsMonsters() {
        return active && movement >= FIRST_GROUND_MOVEMENT;
    }

    /**
     * Vrai si un combattant peut se tenir ici. Comme dans le client, le type 1 (décor, eau) ne se traverse pas en
     * combat : il y est dessiné comme un obstacle ou un trou.
     */
    public boolean holdsFighters() {
        return walkable && movement >= FIRST_FIGHT_MOVEMENT;
    }

    public boolean hasInteractiveObject() {
        return interactiveObject != NO_OBJECT;
    }
}
