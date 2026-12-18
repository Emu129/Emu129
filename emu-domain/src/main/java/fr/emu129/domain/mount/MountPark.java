package fr.emu129.domain.mount;

/**
 * Un enclos public : tout le monde peut y laisser ses dragodindes à l'étable, et chacun n'y voit que les
 * siennes.
 *
 * @param mapId  carte de l'enclos
 * @param cellId cellule de sa barrière
 * @param size   nombre de dragodindes que l'enclos peut accueillir en liberté, tel que l'affiche le client
 */
public record MountPark(int mapId, int cellId, int size) {

    /** Les dragodindes qu'un personnage peut laisser à l'étable d'un même enclos. */
    public static final int STABLE_CAPACITY = 100;

    public MountPark {
        if (mapId <= 0 || cellId < 0 || size < 0) {
            throw new IllegalArgumentException("Invalid mount park on map " + mapId);
        }
    }
}
