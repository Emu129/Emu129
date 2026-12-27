package fr.emu129.domain.mount;

import java.util.Map;

/**
 * Un enclos. Public, tout le monde peut y laisser ses dragodindes, à l'étable (chacun n'y voit que les siennes) ou en
 * liberté, où tous les voient. Sinon il se vend aux guildes, et ne sert qu'aux membres de celle qui le possède.
 *
 * @param mapId       carte de l'enclos
 * @param cellId      cellule de sa barrière
 * @param size        nombre de dragodindes en liberté : par personnage dans un enclos public, en tout dans un autre
 * @param spawnCellId cellule où entre une dragodinde qu'on y laisse en liberté
 * @param price       prix quand il n'est à personne ; 0 pour un enclos public
 * @param fixtures    objets d'élevage posés d'avance, par cellule : ils ne s'usent pas et personne ne les retire
 */
public record MountPark(int mapId, int cellId, int size, int spawnCellId, long price,
                        Map<Integer, BreedingItem> fixtures) {

    /** Les dragodindes qu'un personnage peut laisser à l'étable d'un même enclos. */
    public static final int STABLE_CAPACITY = 100;
    /** Les objets d'élevage qu'un personnage peut poser dans un même enclos public. */
    public static final int LAID_OBJECTS_PER_PLAYER = 10;

    public MountPark {
        if (mapId <= 0 || cellId < 0 || size < 0 || spawnCellId < 0 || price < 0) {
            throw new IllegalArgumentException("Invalid mount park on map " + mapId);
        }
        fixtures = Map.copyOf(fixtures);
    }

    /** Un enclos public. */
    public MountPark(int mapId, int cellId, int size, int spawnCellId, Map<Integer, BreedingItem> fixtures) {
        this(mapId, cellId, size, spawnCellId, 0, fixtures);
    }

    public boolean isPublic() {
        return price == 0;
    }

    /** Les objets d'élevage que la guilde qui le possède peut y poser. */
    public int maxLaidObjects() {
        return size;
    }
}
