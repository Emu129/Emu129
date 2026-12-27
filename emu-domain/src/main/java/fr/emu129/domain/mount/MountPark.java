package fr.emu129.domain.mount;

import java.util.Map;

/**
 * Un enclos public : tout le monde peut y laisser ses dragodindes, à l'étable (chacun n'y voit que les siennes) ou
 * en liberté, où tous les voient.
 *
 * @param mapId       carte de l'enclos
 * @param cellId      cellule de sa barrière
 * @param size        nombre de dragodindes que chacun peut y laisser en liberté
 * @param spawnCellId cellule où entre une dragodinde qu'on y laisse en liberté
 * @param fixtures    objets d'élevage posés d'avance, par cellule : ils ne s'usent pas et personne ne les retire
 */
public record MountPark(int mapId, int cellId, int size, int spawnCellId, Map<Integer, BreedingItem> fixtures) {

    /** Les dragodindes qu'un personnage peut laisser à l'étable d'un même enclos. */
    public static final int STABLE_CAPACITY = 100;
    /** Les objets d'élevage qu'un personnage peut poser dans un même enclos. */
    public static final int LAID_OBJECTS_PER_PLAYER = 10;

    public MountPark {
        if (mapId <= 0 || cellId < 0 || size < 0 || spawnCellId < 0) {
            throw new IllegalArgumentException("Invalid mount park on map " + mapId);
        }
        fixtures = Map.copyOf(fixtures);
    }
}
