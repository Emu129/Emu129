package fr.emu129.domain.world;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

class MovementPathTest {

    private static final int WIDTH = 15;
    private static final int CELLS = 479;
    private static final String WALKABLE = "HhGaeaaaaa";
    private static final String BLOCKED = "Hhaaeaaaaa";

    private static MapLayout layout(Set<Integer> blocked) {
        StringBuilder data = new StringBuilder();
        for (int cell = 0; cell < CELLS; cell++) {
            data.append(blocked.contains(cell) ? BLOCKED : WALKABLE);
        }
        return MapLayout.of(new GameMap(1, "v", "", WIDTH, 17, MapCoordinates.UNKNOWN, data.toString()));
    }

    @Test
    void decodesWalkableCellsAndInteractiveObjects() {
        MapLayout layout = MapLayout.of(new GameMap(1, "v", "", WIDTH, 17, MapCoordinates.UNKNOWN,
                WALKABLE + BLOCKED + "HhGaeaacbs"));
        assertThat(layout.cellCount()).isEqualTo(3);
        assertThat(layout.isWalkable(0)).isTrue();
        assertThat(layout.isWalkable(1)).isFalse();
        assertThat(layout.cell(2).orElseThrow().interactiveObject()).isEqualTo(82);
        assertThat(layout.cell(3)).isEmpty();
    }

    @Test
    void stopsInFrontOfAnInteractiveObjectRatherThanOnIt() {
        StringBuilder data = new StringBuilder(WALKABLE.repeat(CELLS));
        // Un objet interactif praticable (une poubelle, un zaap…) sur la cellule 133.
        data.replace(133 * 10, 134 * 10, "HhGaeaacbs");
        MapLayout layout = MapLayout.of(new GameMap(1, "v", "", WIDTH, 17, MapCoordinates.UNKNOWN, data.toString()));

        MovementPath towardsObject = MovementPath.validate(layout, 100,
                List.of(new PathStep(Orientation.EAST, 103), new PathStep(Orientation.SOUTH_EAST, 133))).orElseThrow();
        MovementPath stopped = towardsObject.stoppedBeforeObject(layout).orElseThrow();
        assertThat(stopped.destination()).isEqualTo(118);
        assertThat(stopped.finalOrientation()).as("facing the object").isEqualTo(Orientation.SOUTH_EAST);

        MovementPath alongTheRow = MovementPath.validate(layout, 100, List.of(new PathStep(Orientation.EAST, 103)))
                .orElseThrow();
        assertThat(alongTheRow.stoppedBeforeObject(layout)).contains(alongTheRow);

        MovementPath oneStep = MovementPath.validate(layout, 118, List.of(new PathStep(Orientation.SOUTH_EAST, 133)))
                .orElseThrow();
        assertThat(oneStep.stoppedBeforeObject(layout)).as("already in front of it").isEmpty();
    }

    @Test
    void neighboursFollowTheDiamondGrid() {
        assertThat(Orientation.EAST.neighbourOf(100, WIDTH)).isEqualTo(101);
        assertThat(Orientation.SOUTH_EAST.neighbourOf(100, WIDTH)).isEqualTo(115);
        assertThat(Orientation.SOUTH.neighbourOf(100, WIDTH)).isEqualTo(129);
        assertThat(Orientation.NORTH_WEST.neighbourOf(115, WIDTH)).isEqualTo(100);
        assertThat(Orientation.fromId(8)).isEmpty();
    }

    @Test
    void acceptsAValidPath() {
        MovementPath path = MovementPath.validate(layout(Set.of()), 100,
                List.of(new PathStep(Orientation.EAST, 103), new PathStep(Orientation.SOUTH_EAST, 133))).orElseThrow();
        assertThat(path.destination()).isEqualTo(133);
        assertThat(path.finalOrientation()).isEqualTo(Orientation.SOUTH_EAST);
        assertThat(path.passesThrough(118, layout(Set.of()))).isTrue();
        assertThat(path.passesThrough(200, layout(Set.of()))).isFalse();
    }

    @Test
    void stopsBeforeAnObstacle() {
        MovementPath path = MovementPath.validate(layout(Set.of(102)), 100,
                List.of(new PathStep(Orientation.EAST, 105), new PathStep(Orientation.SOUTH_EAST, 135))).orElseThrow();
        assertThat(path.steps()).containsExactly(new PathStep(Orientation.EAST, 101));
    }

    @Test
    void refusesIncoherentOrUselessPaths() {
        MapLayout layout = layout(Set.of());
        assertThat(MovementPath.validate(layout, 100, List.of(new PathStep(Orientation.EAST, 99)))).isEmpty();
        assertThat(MovementPath.validate(layout, 100, List.of(new PathStep(Orientation.WEST, 9999)))).isEmpty();
        assertThat(MovementPath.validate(layout(Set.of(101)), 100, List.of(new PathStep(Orientation.EAST, 103))))
                .isEmpty();
        assertThat(MovementPath.validate(layout, 470, List.of(new PathStep(Orientation.SOUTH, 470 + 29)))).isEmpty();
    }
}
