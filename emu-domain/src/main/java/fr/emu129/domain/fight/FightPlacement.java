package fr.emu129.domain.fight;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.Orientation;

/**
 * Cellules de placement pour une carte qui n'en a pas : les plus proches du joueur pour son équipe, les plus
 * proches du groupe de monstres pour l'autre, toutes marchables.
 */
public final class FightPlacement {

    private FightPlacement() {
    }

    /**
     * @param perTeam cellules voulues par équipe ; il peut y en avoir moins si la carte manque de place
     */
    public static FightPlaces around(MapLayout layout, int challengerCell, int defenderCell, int perTeam) {
        MapLayout ground = Objects.requireNonNull(layout, "layout").forFights();
        Set<Integer> taken = new HashSet<>();
        List<Integer> challengers = nearest(ground, challengerCell, perTeam, taken, Set.of(defenderCell));
        taken.addAll(challengers);
        List<Integer> defenders = nearest(ground, defenderCell, perTeam, taken, Set.of());
        return new FightPlaces(challengers, defenders);
    }

    /** Parcours en largeur à partir de la cellule de départ, sans traverser les obstacles. */
    private static List<Integer> nearest(MapLayout layout, int origin, int wanted, Set<Integer> taken,
                                         Set<Integer> avoided) {
        List<Integer> found = new ArrayList<>();
        Deque<Integer> queue = new ArrayDeque<>();
        Set<Integer> seen = new HashSet<>();
        int start = layout.isWalkable(origin) ? origin : layout.nearestWalkable(origin).orElse(-1);
        if (start < 0) {
            return found;
        }
        queue.add(start);
        seen.add(start);
        while (!queue.isEmpty() && found.size() < wanted) {
            int cell = queue.poll();
            if (!taken.contains(cell) && !avoided.contains(cell)) {
                found.add(cell);
            }
            for (Orientation direction : Orientation.values()) {
                int next = direction.neighbourOf(cell, layout.width());
                if (layout.areNeighbours(cell, next) && layout.isWalkable(next) && seen.add(next)) {
                    queue.add(next);
                }
            }
        }
        return found;
    }
}
