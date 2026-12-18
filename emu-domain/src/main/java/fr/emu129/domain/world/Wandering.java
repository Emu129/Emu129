package fr.emu129.domain.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.random.RandomGenerator;

/**
 * Petites promenades des groupes de monstres hors combat : quelques cellules en ligne droite, dans une
 * diagonale, sur le sol seulement (ni eau ni décor), sans traverser d'obstacle ni de cellule réservée
 * (téléporteur, PNJ, autre groupe).
 */
public final class Wandering {

    private static final List<Orientation> DIAGONALS = List.of(Orientation.SOUTH_EAST, Orientation.SOUTH_WEST,
            Orientation.NORTH_WEST, Orientation.NORTH_EAST);
    private static final int MAX_STEPS = 3;

    private final RandomGenerator random;

    public Wandering(RandomGenerator random) {
        this.random = Objects.requireNonNull(random, "random");
    }

    /** @return vide si la direction tirée est bloquée dès la première cellule */
    public Optional<MovementPath> nextMove(MapLayout layout, int start, Set<Integer> blocked) {
        Orientation direction = DIAGONALS.get(random.nextInt(DIAGONALS.size()));
        int wanted = 1 + random.nextInt(MAX_STEPS);
        List<Integer> cells = new ArrayList<>();
        int current = start;
        while (cells.size() < wanted) {
            int next = direction.neighbourOf(current, layout.width());
            if (!layout.areNeighbours(current, next) || !layout.holdsMonsters(next) || blocked.contains(next)) {
                break;
            }
            cells.add(next);
            current = next;
        }
        if (cells.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new MovementPath(start, List.of(new PathStep(direction, cells.getLast()))));
    }
}
