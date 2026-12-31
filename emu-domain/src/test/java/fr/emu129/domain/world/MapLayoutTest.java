package fr.emu129.domain.world;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;

/** Les cellules d'une carte : ce que le serveur lit des données du client, voisinage et passages ouverts ou fermés. */
class MapLayoutTest {

    private static final int WIDTH = 15;
    private static final int CELLS = 479;
    private static final String GROUND = "HhGaeaaaaa";
    private static final String WALL = "Hhaaeaaaaa";

    private static MapLayout layout(String cells) {
        return MapLayout.of(new GameMap(7411, "v", "", WIDTH, 17, MapCoordinates.UNKNOWN, cells));
    }

    private static MapLayout walls(int... grounds) {
        StringBuilder data = new StringBuilder(WALL.repeat(CELLS));
        for (int cell : grounds) {
            data.replace(cell * 10, cell * 10 + 10, GROUND);
        }
        return layout(data.toString());
    }

    @Test
    void groundIsWalkableAndAWallIsNot() {
        MapLayout layout = layout(GROUND + WALL + GROUND.repeat(CELLS - 2));

        assertThat(layout.width()).isEqualTo(WIDTH);
        assertThat(layout.cellCount()).isEqualTo(CELLS);
        assertThat(layout.cells()).hasSize(CELLS);
        assertThat(layout.cell(0).orElseThrow())
                .isEqualTo(new MapCell(0, true, true, MapCell.NO_OBJECT, true, 4));
        assertThat(layout.cell(1).orElseThrow())
                .isEqualTo(new MapCell(1, false, true, MapCell.NO_OBJECT, true, 0));
        assertThat(layout.isWalkable(0)).isTrue();
        assertThat(layout.isWalkable(1)).isFalse();
        assertThat(layout.isWalkable(-1)).isFalse();
        assertThat(layout.isWalkable(CELLS)).isFalse();
        assertThat(layout.cell(CELLS - 1)).isPresent();
        assertThat(layout.cell(CELLS)).isEmpty();
        assertThat(layout.cell(-1)).isEmpty();
    }

    @Test
    void theInteractiveObjectIsReadFromTheLastThreeCharacters() {
        // d : interactif, et le bit 12 du numéro ; c puis f : 2 × 64 + 5.
        MapLayout layout = layout("HhGaeaadcf" + "HhGaeaabcf" + "bhGaeaacab" + "chGaeaacab" + GROUND.repeat(CELLS - 4));

        assertThat(layout.cell(0).orElseThrow().interactiveObject()).isEqualTo(4096 + 128 + 5);
        assertThat(layout.cell(1).orElseThrow().interactiveObject()).as("not interactive").isEqualTo(MapCell.NO_OBJECT);
        assertThat(layout.cell(2).orElseThrow())
                .as("b : line of sight only").isEqualTo(new MapCell(2, true, true, 1, false, 4));
        assertThat(layout.cell(3).orElseThrow())
                .as("c : one more high bit, no line of sight").isEqualTo(new MapCell(3, true, false, 8192 + 1, false, 4));
    }

    @Test
    void passagesOpenOrCloseCellsWhateverTheClientSays() {
        MapLayout layout = walls(0, 1);

        MapLayout changed = layout.withPassages(Map.of(1, false, 2, true));

        assertThat(layout.withPassages(Map.of())).isSameAs(layout);
        assertThat(changed.cell(0)).isEqualTo(layout.cell(0));
        assertThat(changed.cell(1).orElseThrow()).isEqualTo(new MapCell(1, false, true, MapCell.NO_OBJECT, true, 0));
        assertThat(changed.cell(2).orElseThrow()).isEqualTo(new MapCell(2, true, true, MapCell.NO_OBJECT, true, 4));
        assertThat(changed.cellCount()).isEqualTo(CELLS);
        assertThat(changed.width()).isEqualTo(WIDTH);
        assertThat(layout.isWalkable(1)).as("the original is untouched").isTrue();
    }

    @Test
    void theNearestWalkableCellIsItselfOrTheClosestOne() {
        assertThat(walls().nearestWalkable(100)).isEmpty();
        assertThat(walls(40).nearestWalkable(100)).contains(40);
        assertThat(walls(40, 100).nearestWalkable(100)).contains(100);
        assertThat(walls(40, 99, 130).nearestWalkable(100)).contains(99);
        assertThat(walls(0, 2).nearestWalkable(1)).as("the first of two equally close cells").contains(0);
    }

    @Test
    void neighboursTouchOnScreenAndNeverAcrossTheEdgeOfTheMap() {
        MapLayout layout = layout(GROUND.repeat(CELLS));

        assertThat(layout.distance(0, 1)).isEqualTo(1.0);
        assertThat(layout.distance(0, 29)).isEqualTo(2.0);
        assertThat(layout.distance(0, 15)).isEqualTo(Math.hypot(0.5, 1));
        assertThat(layout.areNeighbours(0, 1)).isTrue();
        assertThat(layout.areNeighbours(0, 15)).isTrue();
        assertThat(layout.areNeighbours(15, 30)).isTrue();
        assertThat(layout.areNeighbours(0, 0)).isFalse();
        assertThat(layout.areNeighbours(0, 29)).isFalse();
        assertThat(layout.areNeighbours(14, 15)).as("end of a line, start of the next").isFalse();
        assertThat(layout.areNeighbours(0, -1)).isFalse();
        assertThat(layout.areNeighbours(CELLS, CELLS - 1)).isFalse();
    }

    @Test
    void closeCellsAreAFewStepsApart() {
        MapLayout layout = layout(GROUND.repeat(CELLS));

        assertThat(layout.areClose(0, 0)).isTrue();
        assertThat(layout.areClose(0, 3)).isTrue();
        assertThat(layout.areClose(0, 4)).isFalse();
        assertThat(layout.areClose(0, 29)).as("two lines below").isTrue();
        assertThat(layout.areClose(0, 58)).as("four lines below").isFalse();
        assertThat(layout.areClose(-1, 0)).isFalse();
        assertThat(layout.areClose(0, CELLS)).isFalse();
    }

    @Test
    void sceneryIsClosedToFightersOnly() {
        // Cellule 307 de la carte 10338 : un bloc de décor, de type 1.
        MapLayout layout = layout("Ghiaeaad1m" + GROUND.repeat(CELLS - 1));

        MapLayout fight = layout.forFights();

        assertThat(layout.isWalkable(0)).as("still crossed outside fights").isTrue();
        assertThat(fight.isWalkable(0)).isFalse();
        assertThat(fight.isWalkable(1)).isTrue();
        assertThat(fight.forFights()).isSameAs(fight);
    }
}
