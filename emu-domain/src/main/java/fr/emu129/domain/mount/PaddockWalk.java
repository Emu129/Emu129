package fr.emu129.domain.mount;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

import fr.emu129.domain.world.MapCell;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.MovementPath;
import fr.emu129.domain.world.Orientation;
import fr.emu129.domain.world.PathStep;

/**
 * Quelques pas d'une dragodinde dans son enclos, en ligne droite. Elle s'arrête devant la clôture, devant une autre
 * dragodinde, ou devant un objet d'élevage, dont elle peut alors se servir.
 *
 * @param path   vide si elle reste sur place
 * @param cellId où elle s'arrête
 * @param facing où elle regarde
 * @param object cellule de l'objet d'élevage qui l'a arrêtée
 * @param met    cellule de l'autre dragodinde qui l'a arrêtée
 */
public record PaddockWalk(Optional<MovementPath> path, int cellId, Orientation facing, OptionalInt object,
                          OptionalInt met) {

    /** Une dragodinde avance dans les diagonales de l'écran, comme les groupes de monstres. */
    public static final List<Orientation> DIRECTIONS = List.of(Orientation.SOUTH_EAST, Orientation.SOUTH_WEST,
            Orientation.NORTH_WEST, Orientation.NORTH_EAST);

    public PaddockWalk {
        Objects.requireNonNull(path, "path");
        Objects.requireNonNull(facing, "facing");
        Objects.requireNonNull(object, "object");
        Objects.requireNonNull(met, "met");
    }

    /**
     * @param steps    nombre de cellules qu'elle voudrait parcourir
     * @param objects  cellules des objets d'élevage
     * @param occupied cellules des autres dragodindes
     */
    public static PaddockWalk of(MapLayout layout, int start, Orientation direction, int steps,
                                 Set<Integer> objects, Set<Integer> occupied) {
        int current = start;
        OptionalInt object = OptionalInt.empty();
        OptionalInt met = OptionalInt.empty();
        for (int i = 0; i < steps; i++) {
            int next = direction.neighbourOf(current, layout.width());
            if (!layout.areNeighbours(current, next)) {
                break;
            }
            if (occupied.contains(next)) {
                met = OptionalInt.of(next);
                break;
            }
            if (objects.contains(next)) {
                object = OptionalInt.of(next);
                break;
            }
            if (!layout.cell(next).map(MapCell::isPaddock).orElse(false)) {
                break;
            }
            current = next;
        }
        Optional<MovementPath> path = current == start ? Optional.empty()
                : Optional.of(new MovementPath(start, List.of(new PathStep(direction, current))));
        return new PaddockWalk(path, current, direction, object, met);
    }

    /** La diagonale qui rapproche le plus de cette cellule. */
    public static Orientation towards(MapLayout layout, int from, int target) {
        Orientation best = DIRECTIONS.getFirst();
        double shortest = Double.MAX_VALUE;
        for (Orientation direction : DIRECTIONS) {
            int next = direction.neighbourOf(from, layout.width());
            double distance = layout.distance(next, target);
            if (distance < shortest) {
                shortest = distance;
                best = direction;
            }
        }
        return best;
    }

    public static Orientation awayFrom(MapLayout layout, int from, int target) {
        return Orientation.values()[(towards(layout, from, target).ordinal() + 4) % Orientation.values().length];
    }
}
