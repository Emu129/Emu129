package fr.emu129.domain.world;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import java.util.SplittableRandom;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

class PathfinderTest {

    private static final int WIDTH = 15;
    private static final int CELLS = 479;
    private static final String WALKABLE = "HhGaeaaaaa";
    private static final String BLOCKED = "HhaaeaaaaA";

    private static MapLayout layout(Set<Integer> blocked) {
        StringBuilder data = new StringBuilder();
        for (int cell = 0; cell < CELLS; cell++) {
            data.append(blocked.contains(cell) ? BLOCKED : WALKABLE);
        }
        return MapLayout.of(new GameMap(1, "v", "", WIDTH, 17, MapCoordinates.UNKNOWN, data.toString()));
    }

    @Test
    void goesStraightWhenNothingIsInTheWay() {
        MovementPath path = new Pathfinder(layout(Set.of())).find(90, 93, cell -> false).orElseThrow();
        assertThat(path.steps()).containsExactly(new PathStep(Orientation.EAST, 93));
    }

    @Test
    void goesAroundObstaclesAndStaysOnTheMap() {
        MapLayout layout = layout(Set.of(92, 78, 107));
        MovementPath path = new Pathfinder(layout).find(90, 94, cell -> cell == 93).orElseThrow();
        assertThat(path.destination()).isEqualTo(94);
        assertThat(path.cells(layout)).doesNotContain(92, 78, 107, 93);
    }

    @Test
    void everyPathIsOneTheServerWouldAcceptFromAPlayer() {
        SplittableRandom random = new SplittableRandom(3);
        Set<Integer> blocked = random.ints(120, 0, CELLS).boxed().collect(Collectors.toSet());
        MapLayout layout = layout(blocked);
        Pathfinder pathfinder = new Pathfinder(layout);
        int found = 0;
        for (int draw = 0; draw < 300; draw++) {
            int start = random.nextInt(CELLS);
            int destination = random.nextInt(CELLS);
            if (blocked.contains(start)) {
                continue;
            }
            var path = pathfinder.find(start, destination, cell -> false);
            if (path.isPresent()) {
                found++;
                assertThat(MovementPath.validate(layout, start, path.get().steps())).isEqualTo(path);
                int previous = start;
                for (int cell : path.get().cells(layout)) {
                    assertThat(layout.distance(previous, cell)).isLessThanOrEqualTo(2);
                    previous = cell;
                }
            }
        }
        assertThat(found).isGreaterThan(100);
    }

    @Test
    void findsNothingWhereNothingLeads() {
        Pathfinder pathfinder = new Pathfinder(layout(Set.of(200)));
        assertThat(pathfinder.find(100, 200, cell -> false)).isEmpty();
        assertThat(pathfinder.find(100, 100, cell -> false)).isEmpty();
        assertThat(pathfinder.find(90, 94, cell -> cell != 94)).isEmpty();
    }
}
