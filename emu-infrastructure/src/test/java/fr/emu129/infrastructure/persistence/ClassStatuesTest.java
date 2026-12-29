package fr.emu129.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.sqlite.SQLiteDataSource;

import fr.emu129.domain.character.Breed;
import fr.emu129.domain.world.ClassStatue;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.MapPosition;

/** EMU129-348 : chaque classe arrive à sa statue et peut, case par case, marcher partout où elle doit aller. */
class ClassStatuesTest {

    private static final int INCARNAM_AREA = 45;
    private static final int CROSSROADS = 10273;
    private static final int TEMPLE = 10337;
    private static final int GANYMEDE_MAP = 10318;
    private static final int GANYMEDE_CELL = 198;
    private static final int ASTRUB_ZAAP = 7411;
    private static final int CLASS_STATUE = 128;
    private static final double STATUE_FOOT = 2.5;

    @TempDir
    static Path directory;

    private static JdbcTemplate jdbc;
    private static Map<Breed, ClassStatue> statues;
    private static final Map<MapPosition, MapPosition> EXITS = new HashMap<>();
    private static final Map<Integer, MapLayout> LAYOUTS = new HashMap<>();

    @BeforeAll
    static void migrateDatabase() {
        SQLiteDataSource dataSource = new SQLiteDataSource();
        dataSource.setUrl("jdbc:sqlite:" + directory.resolve("world.db"));
        Flyway.configure().dataSource(dataSource).locations("classpath:db/world").load().migrate();
        jdbc = new JdbcTemplate(dataSource);
        statues = new JdbcClassStatueRepository(jdbc).findAll();
        jdbc.query("SELECT * FROM map_exits", row -> {
            EXITS.put(new MapPosition(row.getInt("map_id"), row.getInt("cell_id")),
                    new MapPosition(row.getInt("target_map_id"), row.getInt("target_cell_id")));
        });
    }

    @Test
    void everyClassHasItsOwnStatues() {
        assertThat(statues).containsOnlyKeys(Breed.values());
        assertThat(statues.values()).extracting(statue -> statue.incarnam().mapId()).doesNotHaveDuplicates()
                .allMatch(ClassStatuesTest::isInIncarnam);
        assertThat(statues.values()).extracting(statue -> statue.astrub().mapId()).doesNotHaveDuplicates()
                .noneMatch(ClassStatuesTest::isInIncarnam);
    }

    @ParameterizedTest
    @EnumSource
    void aClassArrivesOnFreeGround(Breed breed) {
        for (MapPosition arrival : List.of(statues.get(breed).incarnam(), statues.get(breed).astrub())) {
            assertThat(layoutOf(arrival.mapId()).isWalkable(arrival.cellId())).as(arrival.toString()).isTrue();
            assertThat(EXITS).doesNotContainKey(arrival);
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM npc_placements WHERE map_id = ? AND cell_id = ?",
                    Integer.class, arrival.mapId(), arrival.cellId())).isZero();
        }
    }

    @ParameterizedTest
    @EnumSource
    void aClassArrivesInAstrubAtTheFootOfAStatue(Breed breed) {
        MapPosition arrival = statues.get(breed).astrub();
        MapLayout layout = layoutOf(arrival.mapId());
        Set<Integer> drawings = new HashSet<>(jdbc.queryForList(
                "SELECT gfx_id FROM interactive_object_graphics WHERE type_id = ?", Integer.class, CLASS_STATUE));

        assertThat(layout.cells()).filteredOn(cell -> drawings.contains(cell.interactiveObject())).singleElement()
                .satisfies(statue -> assertThat(layout.distance(statue.id(), arrival.cellId()))
                        .isLessThanOrEqualTo(STATUE_FOOT + 1));
    }

    @ParameterizedTest
    @EnumSource
    void aBeginnerWalksFromItsStatueToGanymede(Breed breed) {
        Map<Integer, Set<Integer>> walked = walkFrom(statues.get(breed).incarnam());

        assertThat(walked).containsKeys(CROSSROADS, TEMPLE, GANYMEDE_MAP);
        MapLayout edge = layoutOf(GANYMEDE_MAP);
        assertThat(walked.get(GANYMEDE_MAP)).as("beside Ganymede")
                .anyMatch(cell -> edge.areNeighbours(cell, GANYMEDE_CELL));
        assertThat(walked.keySet()).as("nobody leaves Incarnam without Ganymede")
                .allMatch(ClassStatuesTest::isInIncarnam);
    }

    /** Un détour par la statue d'une autre classe trahit deux chemins mêlés. */
    @ParameterizedTest
    @EnumSource
    void theWayDownCrossesNoOtherStatue(Breed breed) {
        MapPosition start = statues.get(breed).incarnam();
        List<MapPosition> wayDown = exitsOf(start.mapId());
        assertThat(wayDown).as("a single way down").hasSize(1);

        List<Integer> next = exitsOf(wayDown.getFirst().mapId()).stream().map(MapPosition::mapId).distinct().toList();
        assertThat(next).as("the way leads down to the crossroads and back up").containsExactlyInAnyOrder(CROSSROADS,
                start.mapId());
    }

    @ParameterizedTest
    @EnumSource(mode = EnumSource.Mode.EXCLUDE, names = "PANDAWA")
    void aNewcomerWalksFromItsStatueToTheZaapOfAstrub(Breed breed) {
        assertThat(walkFrom(statues.get(breed).astrub())).containsKey(ASTRUB_ZAAP);
    }

    @Test
    void aPandawaFindsAZaapInPandala() {
        assertThat(jdbc.queryForList("SELECT map_id FROM waypoints", Integer.class))
                .anyMatch(walkFrom(statues.get(Breed.PANDAWA).astrub())::containsKey);
    }

    private static List<MapPosition> exitsOf(int map) {
        return EXITS.entrySet().stream().filter(exit -> exit.getKey().mapId() == map).map(Map.Entry::getValue).toList();
    }

    /** Les cases où l'on peut aller à pied, par carte, en prenant toutes les sorties. */
    private static Map<Integer, Set<Integer>> walkFrom(MapPosition start) {
        Map<Integer, Set<Integer>> walked = new HashMap<>();
        Deque<MapPosition> toVisit = new ArrayDeque<>(List.of(start));
        while (!toVisit.isEmpty()) {
            MapPosition here = toVisit.poll();
            if (!walked.computeIfAbsent(here.mapId(), map -> new HashSet<>()).add(here.cellId())) {
                continue;
            }
            MapPosition through = EXITS.get(here);
            if (through != null) {
                toVisit.add(through);
            }
            MapLayout layout = layoutOf(here.mapId());
            int width = layout.width();
            IntStream.of(-width, -width + 1, width - 1, width).map(step -> here.cellId() + step)
                    .filter(cell -> layout.isWalkable(cell) && layout.areNeighbours(here.cellId(), cell))
                    .forEach(cell -> toVisit.add(new MapPosition(here.mapId(), cell)));
        }
        return walked;
    }

    private static boolean isInIncarnam(int map) {
        return jdbc.queryForObject("SELECT s.area_id FROM maps m JOIN sub_areas s ON s.id = m.sub_area_id WHERE m.id = ?",
                Integer.class, map) == INCARNAM_AREA;
    }

    private static MapLayout layoutOf(int map) {
        return LAYOUTS.computeIfAbsent(map, id -> MapLayout.of(new JdbcMapRepository(jdbc,
                new TransactionTemplate(new DataSourceTransactionManager(jdbc.getDataSource()))).findById(id).orElseThrow()));
    }
}
