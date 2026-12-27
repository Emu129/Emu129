package fr.emu129.domain.monster;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

class SummonedMonsterTest {

    private static final List<Integer> LEVELS = List.of(20, 40, 60);

    @Test
    void aFixedGradeIgnoresTheLevelOfThePlayer() {
        assertThat(new SummonedMonster(168, 2).gradeFor(200, LEVELS)).isEqualTo(2);
    }

    @Test
    void aMatchingGradeIsTheFirstAboveThePlayerOrTheStrongest() {
        SummonedMonster dopple = SummonedMonster.matching(168);

        assertThat(dopple.gradeFor(1, LEVELS)).isEqualTo(1);
        assertThat(dopple.gradeFor(19, LEVELS)).isEqualTo(1);
        assertThat(dopple.gradeFor(20, LEVELS)).isEqualTo(2);
        assertThat(dopple.gradeFor(59, LEVELS)).isEqualTo(3);
        assertThat(dopple.gradeFor(200, LEVELS)).isEqualTo(3);
    }
}
