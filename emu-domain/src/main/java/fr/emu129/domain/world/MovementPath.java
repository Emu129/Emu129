package fr.emu129.domain.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Un trajet validé sur une carte : chaque cellule traversée existe et est marchable.
 * Comme sur le serveur officiel, un trajet qui bute sur un obstacle s'arrête juste avant.
 */
public record MovementPath(int start, List<PathStep> steps) {

    /** Au-delà, un segment est forcément faux : la plus grande carte ne fait pas 64 cellules de large. */
    static final int MAX_CELLS_PER_STEP = 64;

    public MovementPath {
        Objects.requireNonNull(steps, "steps");
        steps = List.copyOf(steps);
        if (steps.isEmpty()) {
            throw new IllegalArgumentException("A path has at least one step");
        }
    }

    public int destination() {
        return steps.getLast().cellId();
    }

    public Orientation finalOrientation() {
        return steps.getLast().direction();
    }

    /** Vrai si le trajet passe par cette cellule (départ compris). */
    public boolean passesThrough(int cellId, MapLayout layout) {
        if (cellId == start) {
            return true;
        }
        int current = start;
        for (PathStep step : steps) {
            for (int moves = 0; current != step.cellId() && moves < MAX_CELLS_PER_STEP; moves++) {
                current = step.direction().neighbourOf(current, layout.width());
                if (current == cellId) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Les cellules traversées une à une, départ exclu, arrivée comprise : leur nombre est le coût en PM. */
    public List<Integer> cells(MapLayout layout) {
        Objects.requireNonNull(layout, "layout");
        List<Integer> cells = new ArrayList<>();
        int current = start;
        for (PathStep step : steps) {
            for (int moves = 0; current != step.cellId() && moves < MAX_CELLS_PER_STEP; moves++) {
                current = step.direction().neighbourOf(current, layout.width());
                cells.add(current);
            }
        }
        return List.copyOf(cells);
    }

    /**
     * Le même trajet, arrêté sur une cellule qu'il traverse.
     *
     * @return vide si le trajet ne passe pas par cette cellule ou s'y arrêter revient à ne pas bouger
     */
    public Optional<MovementPath> stoppedAt(int cellId, MapLayout layout) {
        Objects.requireNonNull(layout, "layout");
        List<PathStep> kept = new ArrayList<>();
        int current = start;
        for (PathStep step : steps) {
            for (int moves = 0; current != step.cellId() && moves < MAX_CELLS_PER_STEP; moves++) {
                current = step.direction().neighbourOf(current, layout.width());
                if (current == cellId) {
                    kept.add(new PathStep(step.direction(), cellId));
                    return Optional.of(new MovementPath(start, kept));
                }
            }
            kept.add(step);
        }
        return Optional.empty();
    }

    /**
     * Comme sur le serveur officiel, un trajet qui finit sur un objet interactif (zaap, puits, poubelle, porte…)
     * s'arrête sur la cellule d'avant : le personnage se place devant l'objet, pas dessus. Le client, lui, y
     * marcherait quand la cellule de l'objet est praticable.
     *
     * @return le trajet inchangé s'il ne finit pas sur un objet ; vide si le personnage est déjà devant
     */
    public Optional<MovementPath> stoppedBeforeObject(MapLayout layout) {
        Objects.requireNonNull(layout, "layout");
        boolean onObject = layout.cell(destination()).map(MapCell::hasInteractiveObject).orElse(false);
        if (!onObject) {
            return Optional.of(this);
        }
        List<Integer> crossed = cells(layout);
        return crossed.size() < 2 ? Optional.empty() : stoppedAt(crossed.get(crossed.size() - 2), layout);
    }

    /**
     * Valide le trajet demandé par le client.
     *
     * @return vide si le trajet sort de la carte, n'atteint jamais la cible d'un segment, ou ne fait pas bouger
     */
    public static Optional<MovementPath> validate(MapLayout layout, int start, List<PathStep> requested) {
        Objects.requireNonNull(layout, "layout");
        if (layout.cell(start).isEmpty()) {
            return Optional.empty();
        }
        List<PathStep> accepted = new ArrayList<>();
        int current = start;
        for (PathStep step : requested) {
            if (layout.cell(step.cellId()).isEmpty()) {
                return Optional.empty();
            }
            int cursor = current;
            boolean blocked = false;
            boolean reached = false;
            for (int moves = 0; moves < MAX_CELLS_PER_STEP && !blocked && !reached; moves++) {
                int next = step.direction().neighbourOf(cursor, layout.width());
                if (layout.cell(next).isEmpty()) {
                    return Optional.empty();
                }
                if (layout.isWalkable(next)) {
                    cursor = next;
                    reached = cursor == step.cellId();
                } else {
                    blocked = true;
                }
            }
            if (!reached && !blocked) {
                return Optional.empty();
            }
            if (cursor != current) {
                accepted.add(new PathStep(step.direction(), cursor));
            }
            if (blocked) {
                break;
            }
            current = cursor;
        }
        return accepted.isEmpty() ? Optional.empty() : Optional.of(new MovementPath(start, accepted));
    }
}
