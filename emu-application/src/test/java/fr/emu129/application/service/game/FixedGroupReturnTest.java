package fr.emu129.application.service.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.SplittableRandom;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.InMemoryMonsterRepository;
import fr.emu129.application.fake.InMemoryNpcRepository;
import fr.emu129.application.fake.InMemoryTeleporters;
import fr.emu129.application.fake.TestClock;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.monster.FixedMonsterGroup;
import fr.emu129.domain.monster.MapMonsterRules;
import fr.emu129.domain.monster.MonsterGrade;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPopulator;

/** Retour des groupes fixes vaincus : à leur rythme, et pas à la place d'un groupe ordinaire. */
class FixedGroupReturnTest {

    private static final int MAP = 100;
    private static final int LARVA = 31;
    private static final int VLAD = 107;
    private static final Duration USUAL = Duration.ofSeconds(30);
    private static final Duration DELAY = Duration.ofHours(6);

    private final InMemoryMonsterRepository monsters = new InMemoryMonsterRepository();
    private final TestClock clock = new TestClock();
    private final GameMap map = new GameMap(MAP, "0711291819", "", 15, 17, new MapCoordinates(0, 0, 1),
            "HhGaeaaaaa".repeat(479));
    private final MapPopulations populations = new MapPopulations(new InMemoryNpcRepository(), monsters,
            new InMemoryTeleporters(), new MapPopulator(new SplittableRandom(1)), clock);

    @BeforeEach
    void vladHauntsAMapOfLarvae() {
        monsters.saveMonsters(List.of(new MonsterTemplate(LARVA, "Larve Bleue", 1563, "-1,-1,-1", List.of(2)),
                new MonsterTemplate(VLAD, "Dark Vlad", 1200, "-1,-1,-1", List.of(70))));
        monsters.saveRules(List.of(new MapMonsterRules(MAP, List.of(new MonsterGrade(LARVA, 2)), 2, 1)));
        monsters.saveFixedGroups(List.of(new FixedMonsterGroup(new MapPosition(MAP, 200),
                List.of(new FixedMonsterGroup.Member(VLAD, 70, 70)), false, Optional.of(DELAY))));
    }

    private MonsterGroup defeat(int monsterId) {
        MonsterGroup group = populations.of(map).monsterGroups().stream()
                .filter(found -> leads(found, monsterId)).findFirst().orElseThrow();
        return populations.takeGroup(MAP, group.actorId()).orElseThrow();
    }

    private static boolean leads(MonsterGroup group, int monsterId) {
        return group.members().getFirst().monster().id() == monsterId;
    }

    private long countOf(int monsterId) {
        return populations.of(map).monsterGroups().stream().filter(group -> leads(group, monsterId)).count();
    }

    @Test
    void comesBackAfterItsOwnDelay() {
        MonsterGroup vlad = defeat(VLAD);

        assertThat(populations.returnDelayOf(map, vlad, USUAL)).isEqualTo(DELAY);
        assertThat(populations.timeBeforeReturnOf(VLAD)).contains(DELAY);
        clock.advance(DELAY);
        assertThat(populations.respawn(map, vlad)).isPresent();

        assertThat(populations.timeBeforeReturnOf(VLAD)).isEmpty();
        assertThat(countOf(VLAD)).isEqualTo(1);
        assertThat(countOf(LARVA)).isEqualTo(2);
    }

    @Test
    void ordinaryGroupsKeepTheUsualDelay() {
        MonsterGroup larva = defeat(LARVA);

        assertThat(populations.returnDelayOf(map, larva, USUAL)).isEqualTo(USUAL);
        assertThat(populations.timeBeforeReturnOf(LARVA)).isEmpty();
    }

    @Test
    void doesNotComeBackTwiceWhenTheMapWasReloaded() {
        monsters.saveRules(List.of(new MapMonsterRules(MAP, List.of(), 0, 0)));
        MonsterGroup vlad = defeat(VLAD);
        populations.returnDelayOf(map, vlad, USUAL);
        populations.repopulate(map);

        assertThat(populations.timeBeforeReturnOf(VLAD)).isEmpty();
        assertThat(populations.respawn(map, vlad)).isEmpty();
        assertThat(countOf(VLAD)).isEqualTo(1);
    }
}
