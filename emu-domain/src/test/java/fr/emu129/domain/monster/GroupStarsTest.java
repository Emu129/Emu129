package fr.emu129.domain.monster;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.world.Orientation;

class GroupStarsTest {

    private static final Instant SPAWN = Instant.parse("2026-12-16T20:00:00Z");
    private static final MonsterTemplate LARVA = new MonsterTemplate(31, "Larve Bleue", 1563, "-1,-1,-1",
            List.of(2));
    private static final MonsterGroup GROUP = new MonsterGroup(-1, 260, Orientation.SOUTH_EAST,
            List.of(new MonsterGroup.Member(LARVA, 2)), false, SPAWN);

    @Test
    void aGroupEarnsOneStarPerFullHourOnTheMap() {
        assertThat(GROUP.starBonus(SPAWN)).isZero();
        assertThat(GROUP.starBonus(SPAWN.plus(Duration.ofMinutes(59)))).isZero();
        assertThat(GROUP.starBonus(SPAWN.plus(Duration.ofHours(1)))).isEqualTo(20);
        assertThat(GROUP.starBonus(SPAWN.plus(Duration.ofMinutes(150)))).isEqualTo(40);
    }

    @Test
    void theBonusStopsAtTenStars() {
        assertThat(GROUP.starBonus(SPAWN.plus(Duration.ofDays(3)))).isEqualTo(200);
    }

    @Test
    void anUndatedGroupNeverEarnsStars() {
        MonsterGroup undated = new MonsterGroup(-1, 260, Orientation.SOUTH_EAST,
                List.of(new MonsterGroup.Member(LARVA, 2)));

        assertThat(undated.starBonus(Instant.now())).isZero();
    }

    @Test
    void aGroupKeepsItsAgeWhenItWandersOrChangesId() {
        Instant later = SPAWN.plus(Duration.ofHours(2));

        assertThat(GROUP.movedTo(261, Orientation.NORTH_EAST).starBonus(later)).isEqualTo(40);
        assertThat(GROUP.withActorId(-5).starBonus(later)).isEqualTo(40);
        assertThat(GROUP.withSpawnedAt(later).starBonus(later)).isZero();
    }

    @Test
    void customRulesCanBeFasterOrCapped() {
        GroupStars quick = new GroupStars(Duration.ofMinutes(1), 1, 50);

        assertThat(quick.bonusOf(GROUP, SPAWN.plus(Duration.ofMinutes(30)))).isEqualTo(30);
        assertThat(quick.bonusOf(GROUP, SPAWN.plus(Duration.ofHours(2)))).isEqualTo(50);
    }
}
