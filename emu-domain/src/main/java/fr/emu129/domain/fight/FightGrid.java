package fr.emu129.domain.fight;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import fr.emu129.domain.spell.AreaOfEffect;
import fr.emu129.domain.world.MapCell;
import fr.emu129.domain.world.MapLayout;

/**
 * La carte vue par le combat : chaque cellule a des coordonnées (x, y) sur une grille droite, tournée d'un
 * quart de tour par rapport à l'écran. Un pas de combat change x ou y de 1 (une diagonale à l'écran) ; la
 * distance est la somme des écarts, comme le client la compte pour la portée.
 */
public final class FightGrid {

    /** Points pris sur une ligne de vue par unité de distance : assez pour ne sauter aucune cellule. */
    private static final int SAMPLES_PER_CELL = 8;

    private final MapLayout layout;
    private final int width;

    public FightGrid(MapLayout layout) {
        this.layout = Objects.requireNonNull(layout, "layout").forFights();
        this.width = layout.width();
    }

    /** La carte du combat : voir {@link MapLayout#forFights()}. */
    public MapLayout layout() {
        return layout;
    }

    public int x(int cellId) {
        return (cellId - (width - 1) * y(cellId)) / width;
    }

    public int y(int cellId) {
        int row = cellId / (width * 2 - 1);
        int column = cellId - row * (width * 2 - 1);
        return row - column % width;
    }

    /** La cellule à ces coordonnées, si la carte l'a. */
    public Optional<Integer> cellAt(int x, int y) {
        int cellId = x * width + y * (width - 1);
        if (layout.cell(cellId).isEmpty() || x(cellId) != x || y(cellId) != y) {
            return Optional.empty();
        }
        return Optional.of(cellId);
    }

    public int distance(int from, int to) {
        return Math.abs(x(from) - x(to)) + Math.abs(y(from) - y(to));
    }

    /** Sur la même ligne de combat (même x ou même y). */
    public boolean inLine(int from, int to) {
        return x(from) == x(to) || y(from) == y(to);
    }

    /** Voisines au combat : un pas de distance. */
    public boolean adjacent(int first, int second) {
        return distance(first, second) == 1;
    }

    public boolean walkable(int cellId) {
        return layout.isWalkable(cellId);
    }

    /** Toutes les cellules qu'on rejoint à pied depuis celle-ci au combat, elle comprise, sans compter les combattants. */
    public Set<Integer> zoneOf(int cellId) {
        Set<Integer> zone = new HashSet<>(Set.of(cellId));
        Deque<Integer> queue = new ArrayDeque<>(zone);
        while (!queue.isEmpty()) {
            area(new AreaOfEffect('C', 1), queue.peek(), queue.poll()).stream().filter(zone::add).forEach(queue::add);
        }
        return zone;
    }

    /**
     * Ligne de vue entre deux cellules : aucune cellule traversée entre les deux (les deux bouts exclus) ne
     * doit cacher la vue, ni porter un combattant. Quand la ligne passe exactement entre deux cellules, une
     * seule des deux suffit à laisser passer la vue.
     *
     * @param occupied cellules où se tient un combattant debout
     */
    public boolean lineOfSight(int from, int to, Set<Integer> occupied) {
        int x0 = x(from);
        int y0 = y(from);
        int dx = x(to) - x0;
        int dy = y(to) - y0;
        int samples = (Math.abs(dx) + Math.abs(dy)) * SAMPLES_PER_CELL;
        for (int step = 1; step < samples; step++) {
            List<Integer> xs = candidates(x0 * samples + dx * step, samples);
            List<Integer> ys = candidates(y0 * samples + dy * step, samples);
            boolean seen = false;
            for (int cx : xs) {
                for (int cy : ys) {
                    seen |= transparent(cellAt(cx, cy), from, to, occupied);
                }
            }
            if (!seen) {
                return false;
            }
        }
        return true;
    }

    /** Coordonnée entière la plus proche de numerator / samples ; les deux si c'est pile entre deux. */
    private static List<Integer> candidates(int numerator, int samples) {
        int doubled = 2 * numerator + samples;
        int nearest = Math.floorDiv(doubled, 2 * samples);
        return Math.floorMod(doubled, 2 * samples) == 0 ? List.of(nearest, nearest - 1) : List.of(nearest);
    }

    private boolean transparent(Optional<Integer> cell, int from, int to, Set<Integer> occupied) {
        if (cell.isEmpty()) {
            return false;
        }
        int cellId = cell.get();
        if (cellId == from || cellId == to) {
            return true;
        }
        return layout.cell(cellId).map(MapCell::lineOfSight).orElse(false) && !occupied.contains(cellId);
    }

    /**
     * Cellules touchées par une zone posée sur {@code target}, lancée depuis {@code caster} : seules les
     * cellules praticables de la carte comptent. Formes du client : P point, C cercle, X croix, L ligne
     * (dans l'axe du lancer, à partir de la cible), T ligne perpendiculaire, O anneau, D damier
     * (une case sur deux, à partir du bord) ; une forme inconnue
     * ne touche que la cible.
     */
    public List<Integer> area(AreaOfEffect area, int caster, int target) {
        int tx = x(target);
        int ty = y(target);
        int size = area.size();
        List<int[]> offsets = new ArrayList<>();
        switch (area.shape()) {
            case 'C' -> ring(offsets, 0, size);
            case 'O' -> ring(offsets, size, size);
            case 'D' -> {
                for (int d = size % 2; d <= size; d += 2) {
                    ring(offsets, d, d);
                }
            }
            case 'X' -> {
                offsets.add(new int[] {0, 0});
                for (int d = 1; d <= size; d++) {
                    offsets.add(new int[] {d, 0});
                    offsets.add(new int[] {-d, 0});
                    offsets.add(new int[] {0, d});
                    offsets.add(new int[] {0, -d});
                }
            }
            case 'L' -> {
                int[] direction = direction(caster, target);
                for (int d = 0; d <= size; d++) {
                    offsets.add(new int[] {direction[0] * d, direction[1] * d});
                }
            }
            case 'T' -> {
                int[] direction = direction(caster, target);
                offsets.add(new int[] {0, 0});
                for (int d = 1; d <= size; d++) {
                    offsets.add(new int[] {direction[1] * d, direction[0] * d});
                    offsets.add(new int[] {-direction[1] * d, -direction[0] * d});
                }
            }
            default -> offsets.add(new int[] {0, 0});
        }
        List<Integer> cells = new ArrayList<>();
        for (int[] offset : offsets) {
            cellAt(tx + offset[0], ty + offset[1]).filter(this::walkable).filter(cell -> !cells.contains(cell))
                    .ifPresent(cells::add);
        }
        return List.copyOf(cells);
    }

    /** Toutes les cases à une distance comprise entre min et max du centre. */
    private static void ring(List<int[]> offsets, int min, int max) {
        for (int dx = -max; dx <= max; dx++) {
            for (int dy = -max; dy <= max; dy++) {
                int distance = Math.abs(dx) + Math.abs(dy);
                if (distance >= min && distance <= max) {
                    offsets.add(new int[] {dx, dy});
                }
            }
        }
    }

    /** Axe dominant du lancer, de la cible vers l'extérieur ; vers les x croissants si lanceur et cible se confondent. */
    private int[] direction(int caster, int target) {
        int dx = x(target) - x(caster);
        int dy = y(target) - y(caster);
        if (dx == 0 && dy == 0) {
            return new int[] {1, 0};
        }
        return Math.abs(dx) >= Math.abs(dy) ? new int[] {Integer.signum(dx), 0} : new int[] {0, Integer.signum(dy)};
    }
}
