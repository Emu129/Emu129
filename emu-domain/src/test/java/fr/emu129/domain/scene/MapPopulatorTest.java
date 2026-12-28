package fr.emu129.domain.scene;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SplittableRandom;

import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

import fr.emu129.domain.monster.FixedMonsterGroup;
import fr.emu129.domain.monster.MapMonsterRules;
import fr.emu129.domain.monster.MonsterGrade;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.npc.Npc;
import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.npc.NpcTemplate;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;

class MapPopulatorTest {

    private static final int MAP_ID = 7411;
    private static final String WALKABLE = "HhGaeaaaaa";
    private static final String BLOCKED = "Hhaaeaaaaa";
    /** Praticable pour le client (déplacement 1) mais au milieu de l'eau d'un lac. */
    private static final String WATER = "Hhiaeaaaaa";
    /** Sortie en bord de carte (déplacement 2). */
    private static final String EXIT = "Hhqaeaaaaa";
    /** Sol ordinaire, mais hors du dessin de la carte. */
    private static final String INACTIVE = "hhGaeaaaaa";
    private static final MonsterTemplate LARVA = new MonsterTemplate(31, "Larve Bleue", 1563, "-1,-1,-1",
            List.of(2, 3, 4, 5, 6));
    private static final MonsterTemplate BOAR = new MonsterTemplate(52, "Sanglier", 1500, "-1,-1,-1",
            List.of(10, 12));
    private static final NpcTemplate GUARD = new NpcTemplate(100, "Garde", 9048, 100, 100, 0, -1, -1, -1, "0,0,0,0", -1, 0, -1);

    private final MapPopulator populator = new MapPopulator(new SplittableRandom(42));

    /** Seules les cellules 10 à 19 sont praticables. */
    private static GameMap map() {
        StringBuilder cells = new StringBuilder();
        for (int cell = 0; cell < 479; cell++) {
            cells.append(cell >= 10 && cell < 20 ? WALKABLE : BLOCKED);
        }
        return new GameMap(MAP_ID, "v", "", 15, 17, MapCoordinates.UNKNOWN, cells.toString());
    }

    @RepeatedTest(20)
    void randomGroupsStayOnFreeWalkableCellsWithKnownGrades() {
        MapPopulation population = populator.populate(map(),
                List.of(new NpcSpawn(100, new MapPosition(MAP_ID, 12), Orientation.SOUTH_WEST)), Map.of(100, GUARD),
                Optional.of(new MapMonsterRules(MAP_ID, List.of(new MonsterGrade(31, 2), new MonsterGrade(31, 7),
                        new MonsterGrade(99, 1)), 3, 4)),
                List.of(), Map.of(31, LARVA), Set.of(15));

        assertThat(population.npcs()).containsExactly(new Npc(-1, GUARD, 12, Orientation.SOUTH_WEST));
        assertThat(population.monsterGroups()).hasSize(3).allSatisfy(group -> {
            assertThat(group.cellId()).isBetween(10, 19).isNotIn(12, 15);
            assertThat(group.members()).hasSizeBetween(1, 4)
                    .allSatisfy(member -> assertThat(member).isEqualTo(new MonsterGroup.Member(LARVA, 2)));
        });
        assertThat(population.monsterGroups()).extracting(MonsterGroup::cellId).doesNotHaveDuplicates();
        assertThat(population.monsterGroups()).extracting(MonsterGroup::actorId).containsExactly(-2, -3, -4);
    }

    @RepeatedTest(20)
    void randomGroupsNeverAppearInWaterOnExitsOrOutsideTheMap() {
        StringBuilder cells = new StringBuilder();
        for (int cell = 0; cell < 479; cell++) {
            cells.append(switch (cell % 4) {
                case 0 -> WALKABLE;
                case 1 -> WATER;
                case 2 -> EXIT;
                default -> INACTIVE;
            });
        }
        GameMap lake = new GameMap(MAP_ID, "v", "", 15, 17, MapCoordinates.UNKNOWN, cells.toString());
        MapMonsterRules rules = new MapMonsterRules(MAP_ID, List.of(new MonsterGrade(31, 2)), 8, 1);

        MapPopulation population = populator.populate(lake, List.of(), Map.of(), Optional.of(rules), List.of(),
                Map.of(31, LARVA), Set.of());

        assertThat(population.monsterGroups()).hasSize(8)
                .allSatisfy(group -> assertThat(group.cellId() % 4).isZero());
        assertThat(populator.randomGroup(lake, rules, Map.of(31, LARVA), Set.of(), -50))
                .hasValueSatisfying(group -> assertThat(group.cellId() % 4).isZero());
    }

    @Test
    void fixedGroupsKeepTheirCellAndPickLevelsInRange() {
        MapPopulation population = populator.populate(map(), List.of(), Map.of(), Optional.empty(),
                List.of(new FixedMonsterGroup(new MapPosition(MAP_ID, 300), List.of(
                        new FixedMonsterGroup.Member(52, 11, 20), new FixedMonsterGroup.Member(31, 50, 60)))),
                Map.of(31, LARVA, 52, BOAR), Set.of());

        assertThat(population.monsterGroups()).singleElement().satisfies(group -> {
            assertThat(group.cellId()).isEqualTo(300);
            assertThat(group.motionless()).as("a dungeon guard still wanders").isFalse();
            assertThat(group.members()).containsExactly(new MonsterGroup.Member(BOAR, 12));
        });
    }

    @Test
    void groupsStopWhenTheMapIsFull() {
        MapPopulation population = populator.populate(map(), List.of(), Map.of(),
                Optional.of(new MapMonsterRules(MAP_ID, List.of(new MonsterGrade(31, 3)), 30, 1)),
                List.of(), Map.of(31, LARVA), Set.of());

        assertThat(population.monsterGroups()).hasSize(10);
    }

    @Test
    void unknownNpcAppearanceIsSkipped() {
        assertThat(populator.populate(map(), List.of(new NpcSpawn(5, new MapPosition(MAP_ID, 12), Orientation.EAST)),
                Map.of(), Optional.empty(), List.of(), Map.of(), Set.of())).isEqualTo(MapPopulation.EMPTY);
    }
}
