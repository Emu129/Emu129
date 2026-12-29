package fr.emu129.domain.fight;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.spell.AreaOfEffect;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapLayout;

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
}
