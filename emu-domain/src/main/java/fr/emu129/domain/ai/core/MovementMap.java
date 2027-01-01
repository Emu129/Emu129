package fr.emu129.domain.ai.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.IntPredicate;

import fr.emu129.domain.fight.FightGrid;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.world.MovementPath;
import fr.emu129.domain.world.Orientation;
import fr.emu129.domain.world.PathStep;

/**
 * Les chemins de combat : les cases qu'il atteint avec ses PM, et la vraie distance de marche jusqu'à un but.
 * On ne traverse ni un combattant ni une case impraticable, et une case au contact d'un ennemi arrête la marche.
 */
public final class MovementMap {

    private static final List<Orientation> COMBAT_DIRECTIONS = List.of(Orientation.SOUTH_EAST,
            Orientation.SOUTH_WEST, Orientation.NORTH_WEST, Orientation.NORTH_EAST);
    private static final int[][] OFFSETS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private final FightGrid grid;
    private final int start;
    private final Map<Integer, Integer> steps;
    private final Map<Integer, Integer> cameFrom;

    private MovementMap(FightGrid grid, int start, Map<Integer, Integer> steps, Map<Integer, Integer> cameFrom) {
        this.grid = grid;
        this.start = start;
        this.steps = steps;
        this.cameFrom = cameFrom;
    }

    static MovementMap of(AiTurn turn, int movementPoints) {
        FightGrid grid = turn.grid();
        int start = turn.self().cellId();
        Set<Integer> occupied = turn.fight().occupiedCells();
        List<Fighter> enemies = turn.fight().fighters().stream()
                .filter(other -> other.alive() && other.team() != turn.self().team()).toList();
        Map<Integer, Integer> steps = new LinkedHashMap<>();
        Map<Integer, Integer> cameFrom = new HashMap<>();
        Deque<Integer> queue = new ArrayDeque<>();
        steps.put(start, 0);
        queue.add(start);
        while (!queue.isEmpty()) {
            int cell = queue.poll();
            if (steps.get(cell) >= movementPoints || cell != start && touches(grid, cell, enemies)) {
                continue;
            }
            for (int next : neighbours(grid, cell)) {
                if (!steps.containsKey(next) && !occupied.contains(next)) {
                    steps.put(next, steps.get(cell) + 1);
                    cameFrom.put(next, cell);
                    queue.add(next);
                }
            }
        }
        return new MovementMap(grid, start, steps, cameFrom);
    }

    /** La même carte, réduite à ces cases et à celle où il est. */
    MovementMap keeping(IntPredicate wanted) {
        Map<Integer, Integer> kept = new LinkedHashMap<>(steps);
        kept.keySet().removeIf(cell -> cell != start && !wanted.test(cell));
        return new MovementMap(grid, start, kept, cameFrom);
    }

    public int start() {
        return start;
    }

    /** Les cases atteignables, la sienne comprise, des plus proches aux plus loin. */
    public Set<Integer> cells() {
        return steps.keySet();
    }

    public boolean reaches(int cell) {
        return steps.containsKey(cell);
    }

    /** PM pour y aller. */
    public int cost(int cell) {
        return steps.getOrDefault(cell, Integer.MAX_VALUE);
    }

    /** Le chemin jusqu'à cette case, un segment par changement de direction. */
    public MovementPath pathTo(int destination) {
        List<Integer> cells = new ArrayList<>();
        for (int cell = destination; cell != start; cell = cameFrom.get(cell)) {
            cells.addFirst(cell);
        }
        List<PathStep> path = new ArrayList<>();
        int previous = start;
        for (int cell : cells) {
            int from = previous;
            Orientation direction = COMBAT_DIRECTIONS.stream()
                    .filter(candidate -> candidate.neighbourOf(from, grid.layout().width()) == cell)
                    .findFirst().orElseThrow();
            if (!path.isEmpty() && path.getLast().direction() == direction) {
                path.set(path.size() - 1, new PathStep(direction, cell));
            } else {
                path.add(new PathStep(direction, cell));
            }
            previous = cell;
        }
        return new MovementPath(start, path);
    }

    /**
     * Distance de marche de chaque case jusqu'au but le plus proche, en contournant les combattants (sauf
     * {@code self}, qui va bouger) et les cases impraticables. Sert à avancer dans la bonne direction même quand
     * le but est hors de portée ce tour-ci, au lieu de rester bloqué derrière un allié.
     */
    public static Map<Integer, Integer> walkingDistances(FightGrid grid, Collection<Integer> goals,
                                                         Set<Integer> occupied, int self) {
        Map<Integer, Integer> distances = new HashMap<>();
        Deque<Integer> queue = new ArrayDeque<>();
        for (int goal : goals) {
            if (distances.putIfAbsent(goal, 0) == null) {
                queue.add(goal);
            }
        }
        while (!queue.isEmpty()) {
            int cell = queue.poll();
            for (int next : neighbours(grid, cell)) {
                if (!distances.containsKey(next) && (next == self || !occupied.contains(next))) {
                    distances.put(next, distances.get(cell) + 1);
                    queue.add(next);
                }
            }
        }
        return distances;
    }

    /** La plus courte distance de cette case à l'un de ces combattants, à vol d'oiseau. */
    public static OptionalInt nearest(FightGrid grid, int cell, Collection<Fighter> fighters) {
        return fighters.stream().mapToInt(fighter -> grid.distance(cell, fighter.cellId())).min();
    }

    public static boolean touches(FightGrid grid, int cell, Collection<Fighter> fighters) {
        return fighters.stream().anyMatch(fighter -> grid.adjacent(cell, fighter.cellId()));
    }

    public static List<Integer> neighbours(FightGrid grid, int cell) {
        int x = grid.x(cell);
        int y = grid.y(cell);
        List<Integer> found = new ArrayList<>();
        for (int[] offset : OFFSETS) {
            grid.cellAt(x + offset[0], y + offset[1]).filter(grid::walkable).ifPresent(found::add);
        }
        return found;
    }
}
