package fr.emu129.domain.world;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import java.util.SplittableRandom;

import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

class WanderingTest {

    private static final String WALKABLE = "HhGaeaaaaa";
    private static final String BLOCKED = "Hhaaeaaaaa";

    private final Wandering wandering = new Wandering(new SplittableRandom(3));

    private static MapLayout layout(String cell) {
        return MapLayout.of(new GameMap(1, "v", "", 15, 17, MapCoordinates.UNKNOWN, cell.repeat(479)));
    }

    @RepeatedTest(30)
    void movesOneToThreeCellsInADiagonalWithoutCrossingBlockedCells() {
        MapLayout layout = layout(WALKABLE);
        int start = 240;

        MovementPath path = wandering.nextMove(layout, start, Set.of(start + 15)).orElseThrow();

        assertThat(path.steps()).singleElement().satisfies(step -> assertThat(step.direction())
                .isIn(Orientation.SOUTH_EAST, Orientation.SOUTH_WEST, Orientation.NORTH_WEST, Orientation.NORTH_EAST));
        assertThat(path.passesThrough(start + 15, layout)).isFalse();
        int cells = 0;
        for (int current = start; current != path.destination(); cells++) {
            current = path.finalOrientation().neighbourOf(current, layout.width());
        }
        assertThat(cells).isBetween(1, 3);
    }

    @Test
    void staysPutWhenSurrounded() {
        assertThat(wandering.nextMove(layout(BLOCKED), 240, Set.of())).isEmpty();
    }

    @Test
    void neverWalksIntoWaterNorOntoAMapExit() {
        // Déplacement 1 (eau d'un lac) et 2 (sortie) : le client les dit praticables, pas pour les monstres.
        for (String cell : new String[] {"Hhiaeaaaaa", "Hhqaeaaaaa", "hhGaeaaaaa"}) {
            StringBuilder cells = new StringBuilder();
            for (int id = 0; id < 479; id++) {
                cells.append(id == 240 ? WALKABLE : cell);
            }
            MapLayout layout = MapLayout.of(new GameMap(1, "v", "", 15, 17, MapCoordinates.UNKNOWN,
                    cells.toString()));
            for (int i = 0; i < 20; i++) {
                assertThat(wandering.nextMove(layout, 240, Set.of())).isEmpty();
            }
        }
    }

    @Test
    void neverWrapsAroundTheMapEdge() {
        MapLayout layout = layout(WALKABLE);
        // Cellule 14 : dernière de la première ligne ; vers le nord-est il n'y a plus rien.
        for (int i = 0; i < 50; i++) {
            wandering.nextMove(layout, 14, Set.of()).ifPresent(path ->
                    assertThat(path.finalOrientation()).isIn(Orientation.SOUTH_EAST, Orientation.SOUTH_WEST));
        }
    }
}
