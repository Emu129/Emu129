package fr.emu129.temporis.parchomancy;

import java.util.List;

import fr.emu129.domain.scene.Teleporter;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.plugin.api.PluginWorld;

/**
 * Une salle de la Tour des défis. Toutes ont les mêmes murs : à droite, un escalier monte à la salle du dessus ; à gauche, un
 * autre descend à celle du dessous. Seuls les meubles changent.
 */
record TowerRoom(int mapId) {

    static final TowerRoom HALL = new TowerRoom(20500);
    /** La salle de Mord, au-dessus du hall. */
    static final TowerRoom STUDY = new TowerRoom(20550);
    /** La salle des portails, tout en haut. */
    static final TowerRoom PORTALS = new TowerRoom(20551);

    /** Le palier, devant la porte de l'escalier qui monte. */
    private static final List<Integer> LANDING = List.of(317, 332);
    private static final int FOOT_OF_THE_STAIRS = 374;
    /** Les premières marches de l'escalier qui descend. */
    private static final List<Integer> FIRST_STEPS = List.of(336, 350);
    private static final int TOP_OF_THE_PIT = 352;
    private static final int KIRDOR = 225;
    /** À l'étage des artisans, un coffre occupe sa place. */
    private static final MapPosition KIRDOR_OF_THE_CRAFTSMEN = new MapPosition(20503, 239);

    static TowerRoom ofFloor(int floor) {
        return new TowerRoom(HALL.mapId + floor);
    }

    /** Relie deux salles par leurs escaliers. */
    static void join(PluginWorld world, TowerRoom above, TowerRoom below) {
        above.waysDown().forEach(step -> world.addExit(new Teleporter(step, below.entrance())));
        LANDING.forEach(cell -> world.addExit(new Teleporter(new MapPosition(below.mapId, cell),
                new MapPosition(above.mapId, TOP_OF_THE_PIT))));
    }

    /** Les cellules de l'escalier qui descend. */
    List<MapPosition> waysDown() {
        return FIRST_STEPS.stream().map(cell -> new MapPosition(mapId, cell)).toList();
    }

    /** Où arrive celui qui descend. */
    MapPosition entrance() {
        return new MapPosition(mapId, FOOT_OF_THE_STAIRS);
    }

    /** Où Kirdor surveille les visiteurs. */
    MapPosition kirdor() {
        return mapId == KIRDOR_OF_THE_CRAFTSMEN.mapId() ? KIRDOR_OF_THE_CRAFTSMEN : new MapPosition(mapId, KIRDOR);
    }
}
