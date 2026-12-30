package fr.emu129.temporis.parchomancy;

import java.util.List;
import java.util.Map;
import java.util.Set;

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

    /** La trappe du toit, au-dessus de la salle des portails. */
    static final MapPosition HATCH = new MapPosition(20552, 205);
    private static final int BESIDE_THE_HATCH = 192;

    /** Le palier, devant la porte de l'escalier qui monte. */
    private static final List<Integer> LANDING = List.of(317, 332);
    private static final int FOOT_OF_THE_STAIRS = 374;
    /** Les premières marches de l'escalier qui descend. */
    private static final List<Integer> FIRST_STEPS = List.of(336, 350);
    private static final Set<Integer> FAR_SIDE = Set.of(336, 350, 351, 365);
    private static final int TOP_OF_THE_PIT = 352;
    private static final int KIRDOR = 225;
    /** Sa place dans les salles où un coffre, des pics ou des dalles occupent l'habituelle. */
    private static final Map<Integer, Integer> KIRDOR_ELSEWHERE = Map.ofEntries(Map.entry(20503, 239),
            Map.entry(20504, 238), Map.entry(20505, 238), Map.entry(20508, 238), Map.entry(20509, 239),
            Map.entry(20510, 238),
            Map.entry(20512, 239), Map.entry(20513, 238), Map.entry(20514, 238), Map.entry(20515, 238),
            Map.entry(20517, 239), Map.entry(20518, 238), Map.entry(20519, 365), Map.entry(20520, 238),
            Map.entry(20522, 343), Map.entry(20523, 238), Map.entry(20524, 238), Map.entry(20525, 238),
            Map.entry(20527, 343), Map.entry(20528, 238), Map.entry(20529, 238), Map.entry(20530, 238),
            Map.entry(20532, 238), Map.entry(20533, 238), Map.entry(20534, 238),
            Map.entry(20535, 238), Map.entry(20537, 239), Map.entry(20538, 238), Map.entry(20539, 238),
            Map.entry(20540, 238), Map.entry(20541, 238), Map.entry(20542, 238));
    /** À l'étage 27, la rambarde ferme le pied de l'escalier : comme dans la vidéo, on arrive au fond, près du levier. */
    private static final Map<Integer, Integer> ENTRANCE_ELSEWHERE = Map.of(20527, 162);

    static TowerRoom ofFloor(int floor) {
        return new TowerRoom(HALL.mapId + floor);
    }

    /** Relie deux salles par leurs escaliers. */
    static void join(PluginWorld world, TowerRoom above, TowerRoom below) {
        above.waysDown().forEach(step -> world.addExit(new Teleporter(step, below.entrance())));
        LANDING.forEach(cell -> world.addExit(new Teleporter(new MapPosition(below.mapId, cell),
                new MapPosition(above.mapId, TOP_OF_THE_PIT))));
    }

    /** La porte de la salle des portails donne sur le toit ; la trappe y ramène celui qui n'a pas de défi en cours. */
    static void reachRoof(PluginWorld world) {
        LANDING.forEach(cell -> world.addExit(new Teleporter(new MapPosition(PORTALS.mapId, cell),
                new MapPosition(HATCH.mapId(), BESIDE_THE_HATCH))));
        world.addExit(new Teleporter(HATCH, PORTALS.entrance()));
    }

    /** Le bas de la salle, au pied de l'escalier qui descend : qui y arrive a traversé. */
    boolean isAcross(int cell) {
        return FAR_SIDE.contains(cell);
    }

    /** Les cellules de l'escalier qui descend. */
    List<MapPosition> waysDown() {
        return FIRST_STEPS.stream().map(cell -> new MapPosition(mapId, cell)).toList();
    }

    /** Où arrive celui qui descend. */
    MapPosition entrance() {
        return new MapPosition(mapId, ENTRANCE_ELSEWHERE.getOrDefault(mapId, FOOT_OF_THE_STAIRS));
    }

    /** Où Kirdor surveille les visiteurs. */
    MapPosition kirdor() {
        return new MapPosition(mapId, KIRDOR_ELSEWHERE.getOrDefault(mapId, KIRDOR));
    }
}
