package fr.emu129.domain.alignment;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.alignment.HonourStakes.Contender;

class HonourStakesTest {

    private static HonourStakes duel(int winnerLevel, int winnerGrade, int loserLevel, int loserGrade) {
        return new HonourStakes(List.of(new Contender(winnerLevel, winnerGrade)),
                List.of(new Contender(loserLevel, loserGrade)));
    }

    @Test
    void beatingSomeoneStrongerPaysMore() {
        assertThat(duel(50, 1, 50, 1).gain()).isEqualTo(115);
        assertThat(duel(50, 1, 60, 3).gain()).isEqualTo(131);
        assertThat(duel(60, 3, 50, 1).gain()).isEqualTo(99);
        assertThat(duel(50, 1, 200, 1).gain()).as("the gap stops counting at 20 levels").isEqualTo(135);
        assertThat(new HonourStakes(List.of(new Contender(50, 1)),
                List.of(new Contender(50, 1), new Contender(50, 1))).gain()).isEqualTo(130);
    }

    @Test
    void nothingIsAtStakeMoreThanTwentyLevelsAboveTheLoser() {
        assertThat(duel(70, 1, 50, 1).gain()).isPositive();
        assertThat(duel(71, 1, 50, 1).gain()).isZero();
        assertThat(duel(71, 1, 50, 1).loss(5000)).isZero();
    }

    @Test
    void theLoserGivesUpAShareOfHisHonour() {
        HonourStakes stakes = duel(50, 1, 50, 1);

        assertThat(stakes.loss(10000)).isEqualTo(500);
        assertThat(stakes.loss(600)).isEqualTo(50);
        assertThat(stakes.loss(20)).isEqualTo(20);
    }
}
