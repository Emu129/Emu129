package fr.emu129.application.service.world;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Random;
import java.util.SplittableRandom;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.port.in.world.UseInteractiveObjectUseCase.Passage;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.MazeDoor;
import fr.emu129.domain.world.MazeDoor.Side;

/** Un labyrinthe de cinq salles sur cinq, dont les bords se rejoignent : porte 100 + côté, sortie 200 + côté. */
class MovingMazeTest {

    private static final int SIZE = 5;
    private static final int ORIGIN = MovingMaze.HEART - 12;

    private final MovingMaze maze = maze(1);

    private static MovingMaze maze(long seed) {
        List<MazeDoor> doors = IntStream.range(ORIGIN, ORIGIN + SIZE * SIZE).boxed()
                .flatMap(map -> Stream.of(Side.values()).map(side -> new MazeDoor(map, side, 100 + side.ordinal(),
                        200 + side.ordinal(), nextTo(map, side))))
                .toList();
        return new MovingMaze(() -> doors, new InMemoryPresence(), new SplittableRandom(seed));
    }

    private static int nextTo(int map, Side side) {
        int room = map - ORIGIN;
        int row = room / SIZE + (side == Side.BOTTOM ? 1 : side == Side.TOP ? -1 : 0);
        int column = room % SIZE + (side == Side.RIGHT ? 1 : side == Side.LEFT ? -1 : 0);
        return ORIGIN + Math.floorMod(row, SIZE) * SIZE + Math.floorMod(column, SIZE);
    }

    private static List<Side> openSides(MovingMaze maze, int map) {
        return maze.passagesOn(map).stream().filter(Passage::open).map(door -> Side.values()[door.cellId() - 100])
                .toList();
    }

    private static MapPosition exit(int map, Side side) {
        return new MapPosition(map, 200 + side.ordinal());
    }

    @Test
    void goingThroughADoorForcesToTurn() {
        maze.leftThrough(exit(ORIGIN, Side.RIGHT));

        assertThat(openSides(maze, ORIGIN)).isNotEmpty().doesNotContain(Side.RIGHT);
        assertThat(openSides(maze, ORIGIN + 1)).containsExactlyInAnyOrder(Side.TOP, Side.BOTTOM);
        assertThat(maze.framesOn(ORIGIN + 1)).hasSize(2);
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4, 5, 6, 7, 8})
    void aLonePlayerIsNeverStuckAndReachesTheHeart(long seed) {
        MovingMaze moving = maze(seed);
        Random steps = new Random(seed);
        int map = ORIGIN;
        for (int moves = 0; map != MovingMaze.HEART; moves++) {
            assertThat(moves).isLessThan(5_000);
            List<Side> ways = openSides(moving, map);
            assertThat(ways).as("room %d after %d moves", map, moves).isNotEmpty();
            Side way = ways.get(steps.nextInt(ways.size()));
            moving.leftThrough(exit(map, way));
            assertThat(openSides(moving, map)).as("room %d once left", map).isNotEmpty();
            map = nextTo(map, way);
            assertThat(openDoorsToTheHeart(moving)).as("doors to the heart").isEqualTo(1);
        }
    }

    private static long openDoorsToTheHeart(MovingMaze maze) {
        return IntStream.range(ORIGIN, ORIGIN + SIZE * SIZE).mapToLong(map -> openSides(maze, map).stream()
                .filter(side -> nextTo(map, side) == MovingMaze.HEART).count()).sum();
    }

    @Test
    void aClosedDoorBlocksItsCell() {
        MapLayout plain = MapLayout.of(new GameMap(1, "v", "", 15, 17, MapCoordinates.UNKNOWN,
                "HhGaeaaaaa".repeat(479)));
        maze.leftThrough(exit(ORIGIN, Side.RIGHT));

        MapLayout room = maze.withDoors(ORIGIN + 1, plain);

        assertThat(room.isWalkable(100 + Side.TOP.ordinal())).isTrue();
        assertThat(room.isWalkable(100 + Side.LEFT.ordinal())).isFalse();
        assertThat(maze.withDoors(7411, plain)).as("not in the maze").isSameAs(plain);
        assertThat(maze.passagesOn(7411)).isEmpty();
    }
}
