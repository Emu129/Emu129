package fr.emu129.domain.world;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.function.IntPredicate;

/** Le plus court chemin entre deux cellules d'une carte, comme le trace le client pour un joueur hors combat. */
public final class Pathfinder {

    private static final int NOWHERE = -1;
    /** Deux cellules qui se suivent sont à deux rangées l'une de l'autre au plus : sinon, on a passé le bord. */
    private static final double MAX_STEP = 2.0;

    private final MapLayout layout;

    public Pathfinder(MapLayout layout) {
        this.layout = Objects.requireNonNull(layout, "layout");
    }

    /**
     * Rien si l'on y est déjà ou si rien n'y mène.
     *
     * @param avoided cellules par où ne pas passer ; l'arrivée est permise quand même
     */
    public Optional<MovementPath> find(int start, int destination, IntPredicate avoided) {
        if (start == destination || layout.cell(start).isEmpty() || !layout.isWalkable(destination)) {
            return Optional.empty();
        }
        int cells = layout.cellCount();
        double[] costs = new double[cells];
        Arrays.fill(costs, Double.MAX_VALUE);
        int[] origins = new int[cells];
        Arrays.fill(origins, NOWHERE);
        Orientation[] directions = new Orientation[cells];
        PriorityQueue<Reached> open = new PriorityQueue<>(Comparator.comparingDouble(Reached::estimate));
        costs[start] = 0;
        open.add(new Reached(start, 0, layout.distance(start, destination)));
        while (!open.isEmpty()) {
            Reached current = open.poll();
            if (current.cellId() == destination) {
                return Optional.of(traceBack(start, destination, origins, directions));
            }
            if (current.cost() > costs[current.cellId()]) {
                continue;
            }
            for (Orientation direction : Orientation.values()) {
                int next = direction.neighbourOf(current.cellId(), layout.width());
                if (!layout.isWalkable(next) || next != destination && avoided.test(next)) {
                    continue;
                }
                double step = layout.distance(current.cellId(), next);
                double cost = current.cost() + step;
                if (step <= MAX_STEP && cost < costs[next]) {
                    costs[next] = cost;
                    origins[next] = current.cellId();
                    directions[next] = direction;
                    open.add(new Reached(next, cost, cost + layout.distance(next, destination)));
                }
            }
        }
        return Optional.empty();
    }

    /** Les pas dans la même direction n'en font qu'un, comme dans les chemins du client. */
    private static MovementPath traceBack(int start, int destination, int[] origins, Orientation[] directions) {
        LinkedList<PathStep> steps = new LinkedList<>();
        for (int cell = destination; cell != start; cell = origins[cell]) {
            if (steps.isEmpty() || steps.getFirst().direction() != directions[cell]) {
                steps.addFirst(new PathStep(directions[cell], cell));
            }
        }
        List<PathStep> path = new ArrayList<>(steps);
        return new MovementPath(start, path);
    }

    private record Reached(int cellId, double cost, double estimate) {
    }
}
