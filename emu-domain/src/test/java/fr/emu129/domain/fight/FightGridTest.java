package fr.emu129.domain.fight;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.ai.core.MovementMap;
import fr.emu129.domain.spell.AreaOfEffect;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.MovementPath;
import fr.emu129.domain.world.Orientation;
import fr.emu129.domain.world.PathStep;

class FightGridTest {

    private static final String FLOOR = "HhGaeaaaaa";
    private static final String HOLE = "Hhaaeaaaaa";
    private static final String WALL = "Ghaaeaaaaa";
    private static final int WIDTH = 15;
    private static final int CELLS = 479;

    private static FightGrid grid(int wall, int hole) {
        StringBuilder cells = new StringBuilder();
        for (int cell = 0; cell < CELLS; cell++) {
            cells.append(cell == wall ? WALL : cell == hole ? HOLE : FLOOR);
        }
        return new FightGrid(MapLayout.of(new GameMap(1, "v", "", WIDTH, 17, MapCoordinates.UNKNOWN,
                cells.toString())));
    }

    @Test
    void everyCellHasCoordinatesThatLeadBackToIt() {
        FightGrid grid = grid(-1, -1);
        for (int cell = 0; cell < CELLS; cell++) {
            assertThat(grid.cellAt(grid.x(cell), grid.y(cell))).contains(cell);
        }
    }

    @Test
    void aCombatStepIsAScreenDiagonal() {
        FightGrid grid = grid(-1, -1);

        assertThat(grid.distance(200, 200 + WIDTH)).as("south-east").isEqualTo(1);
        assertThat(grid.distance(200, 200 + WIDTH - 1)).as("south-west").isEqualTo(1);
        assertThat(grid.distance(200, 201)).as("east on screen").isEqualTo(2);
        assertThat(grid.adjacent(200, 215)).isTrue();
        assertThat(grid.inLine(200, 245)).isTrue();
        assertThat(grid.inLine(200, 201)).isFalse();
    }

    @Test
    void wallsAndFightersHideTheTargetButHolesDoNot() {
        assertThat(grid(-1, -1).lineOfSight(200, 245, Set.of())).isTrue();
        assertThat(grid(215, -1).lineOfSight(200, 245, Set.of())).isFalse();
        assertThat(grid(215, -1).lineOfSight(200, 215, Set.of())).as("the wall itself is the target").isTrue();
        assertThat(grid(-1, 215).lineOfSight(200, 245, Set.of())).isTrue();
        assertThat(grid(-1, -1).lineOfSight(200, 245, Set.of(230))).isFalse();
        assertThat(grid(-1, -1).lineOfSight(200, 245, Set.of(245))).as("someone on the target").isTrue();
    }

    @Test
    void areasCoverTheirShapeOnWalkableCells() {
        FightGrid grid = grid(-1, 244);

        assertThat(grid.area(AreaOfEffect.SINGLE_CELL, 200, 230)).containsExactly(230);
        assertThat(grid.area(new AreaOfEffect('C', 1), 200, 230)).as("the hole on 244 is left out")
                .containsExactlyInAnyOrder(230, 245, 215, 230 - WIDTH + 1);
        assertThat(grid.area(new AreaOfEffect('L', 2), 200, 215)).containsExactly(215, 230, 245);
        assertThat(grid.area(new AreaOfEffect('T', 1), 200, 260)).containsExactlyInAnyOrder(260, 274, 246);
        assertThat(grid.area(new AreaOfEffect('D', 1), 200, 260)).containsExactlyInAnyOrder(275, 245, 274, 246);
        assertThat(grid.area(new AreaOfEffect('D', 2), 200, 230)).as("one ring out of two").hasSize(9)
                .contains(230, 260, 200).doesNotContain(245);
        assertThat(grid.area(new AreaOfEffect('O', 1), 200, 260)).containsExactlyInAnyOrder(275, 245, 274, 246);
    }

    @Test
    void nobodyStandsOnASceneryBlock() {
        int block = 215;
        String cells = FLOOR.repeat(block) + "Ghiaeaad1m" + FLOOR.repeat(CELLS - block - 1);
        MapLayout layout = MapLayout.of(new GameMap(1, "v", "", WIDTH, 17, MapCoordinates.UNKNOWN, cells));
        FightGrid grid = new FightGrid(layout);

        assertThat(grid.walkable(block)).isFalse();
        assertThat(MovementMap.neighbours(grid, 200)).doesNotContain(block).hasSize(3);
        assertThat(MovementPath.validate(grid.layout(), 200, List.of(new PathStep(Orientation.SOUTH_EAST, block))))
                .isEmpty();
        assertThat(new FightPlaces(List.of(200, block), List.of(300)).standableOn(layout))
                .isEqualTo(new FightPlaces(List.of(200), List.of(300)));
        FightPlaces generated = FightPlacement.around(layout, 200, 230, 8);
        assertThat(generated.challengers()).hasSize(8).doesNotContain(block);
        assertThat(generated.defenders()).hasSize(8).doesNotContain(block);
    }

    @Test
    void nobodyStartsWalledOffFromTheOtherTeam() {
        int pocket = 215;
        List<Integer> walls = List.of(pocket - WIDTH, pocket + WIDTH, pocket - WIDTH + 1, pocket + WIDTH - 1);
        MapLayout layout = walled(walls);

        FightPlaces places = new FightPlaces(List.of(100, 101), List.of(300, pocket)).standableOn(layout);

        assertThat(places.challengers()).containsExactly(100, 101);
        assertThat(places.defenders()).hasSize(2).startsWith(300).doesNotContain(pocket).doesNotContainAnyElementsOf(walls);
        FightGrid grid = new FightGrid(layout);
        assertThat(grid.distance(pocket, places.defenders().getLast())).as("as close as can be").isEqualTo(2);
        assertThat(grid.zoneOf(100)).containsAll(places.defenders());
        assertThat(grid.zoneOf(pocket)).containsExactly(pocket);
    }

    @Test
    void aMapThatKeepsTheTeamsApartStaysAsItIs() {
        int pocket = 215;
        MapLayout layout = walled(List.of(pocket - WIDTH, pocket + WIDTH, pocket - WIDTH + 1, pocket + WIDTH - 1));
        FightPlaces apart = new FightPlaces(List.of(100, 101), List.of(pocket));

        assertThat(apart.standableOn(layout)).isEqualTo(apart);
    }

    private static MapLayout walled(List<Integer> walls) {
        StringBuilder cells = new StringBuilder(FLOOR.repeat(CELLS));
        walls.forEach(wall -> cells.replace(wall * FLOOR.length(), (wall + 1) * FLOOR.length(), "Ghiaeaad1m"));
        return MapLayout.of(new GameMap(1, "v", "", WIDTH, 17, MapCoordinates.UNKNOWN, cells.toString()));
    }
}
