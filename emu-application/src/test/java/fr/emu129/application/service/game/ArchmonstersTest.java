package fr.emu129.application.service.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.InMemoryMonsterRepository;
import fr.emu129.application.fake.InMemoryNpcRepository;
import fr.emu129.application.fake.InMemoryTeleporters;
import fr.emu129.application.fake.TestClock;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.monster.ArchmonsterZone;
import fr.emu129.domain.monster.FixedMonsterGroup;
import fr.emu129.domain.monster.MapMonsterRules;
import fr.emu129.domain.monster.MonsterGrade;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPopulator;

class ArchmonstersTest {

    private static final int MAP = 100;
    private static final int LARVA = 31;
    private static final int ARCHMONSTER = 2574;
    private static final MonsterTemplate BASE = new MonsterTemplate(LARVA, "Larve Bleue", 1563, "-1,-1,-1",
            List.of(2, 3));
    private static final MonsterTemplate RARE = new MonsterTemplate(ARCHMONSTER, "Larvonika l'Instrument", 1563,
            "-1,-1,-1", List.of(2, 3));
    private static final Duration DELAY = Duration.ofHours(2);

    private final InMemoryMonsterRepository monsters = new InMemoryMonsterRepository();
    private final TestClock clock = new TestClock();
    private final GameMap map = new GameMap(MAP, "0711291819", "", 15, 17, new MapCoordinates(0, 0, 1),
            "HhGaeaaaaa".repeat(479));

    @BeforeEach
    void larvaeLiveOnTheMap() {
        monsters.saveMonsters(List.of(BASE, RARE));
        monsters.saveRules(List.of(new MapMonsterRules(MAP, List.of(new MonsterGrade(LARVA, 3)), 3, 4)));
        monsters.saveArchmonsters(MAP, new ArchmonsterZone(7, Map.of(LARVA, List.of(RARE))));
    }

    private MapPopulations populations(double chance) {
        return new MapPopulations(new InMemoryNpcRepository(), monsters, new InMemoryTeleporters(),
                new MapPopulator(new SplittableRandom(1)), clock, new Archmonsters(monsters, new SplittableRandom(1),
                clock, new Archmonsters.Settings(chance, DELAY)));
    }

    private static List<MonsterGroup.Member> archmonsters(List<MonsterGroup> groups) {
        return groups.stream().flatMap(group -> group.members().stream())
                .filter(member -> member.monster().id() == ARCHMONSTER).toList();
    }

    private static MonsterGroup groupWithArchmonster(List<MonsterGroup> groups) {
        return groups.stream().filter(group -> !archmonsters(List.of(group)).isEmpty()).findFirst().orElseThrow();
    }

    @Test
    void takesThePlaceOfOneOfItsKindAndStaysUniqueInTheZone() {
        List<MonsterGroup> groups = populations(100).of(map).monsterGroups();

        assertThat(groups).hasSize(3);
        assertThat(archmonsters(groups)).containsExactly(new MonsterGroup.Member(RARE, 3));
    }

    @Test
    void neverComesWhenTheChanceIsZero() {
        assertThat(archmonsters(populations(0).of(map).monsterGroups())).isEmpty();
    }

    @Test
    void comesBackOnlyAfterTheDelayOnceDefeated() {
        MapPopulations populations = populations(100);
        MonsterGroup defeated = groupWithArchmonster(populations.of(map).monsterGroups());
        MonsterGroup taken = populations.takeGroup(MAP, defeated.actorId()).orElseThrow();

        assertThat(archmonsters(List.of(populations.respawn(map, taken).orElseThrow()))).isEmpty();

        clock.advance(DELAY);
        MonsterGroup ordinary = populations.of(map).monsterGroups().getFirst();
        populations.takeGroup(MAP, ordinary.actorId());
        assertThat(archmonsters(List.of(populations.respawn(map, ordinary).orElseThrow()))).hasSize(1);
    }

    @Test
    void mayReturnAtOnceWhenTheMapIsReloaded() {
        MapPopulations populations = populations(100);
        populations.of(map);

        assertThat(archmonsters(populations.repopulate(map).current().monsterGroups())).hasSize(1);
    }

    @Test
    void leavesFixedGroupsAlone() {
        monsters.saveRules(List.of(new MapMonsterRules(MAP, List.of(), 0, 0)));
        monsters.saveFixedGroups(List.of(new FixedMonsterGroup(new MapPosition(MAP, 200),
                List.of(new FixedMonsterGroup.Member(LARVA, 2, 3)))));

        List<MonsterGroup> groups = populations(100).of(map).monsterGroups();

        assertThat(groups).hasSize(1);
        assertThat(archmonsters(groups)).isEmpty();
    }
}
