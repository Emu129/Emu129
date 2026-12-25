package fr.emu129.domain.character;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class EnergyTest {

    @Test
    void eachDefeatCostsTenPointsPerLevel() {
        Energy once = Energy.FULL.afterDefeat(new Level(30));
        assertThat(once).isEqualTo(new Energy(9_700, LifeState.ALIVE));
        assertThat(once.isLow()).isFalse();
        assertThat(Energy.of(1_200).afterDefeat(new Level(50)).isLow()).isTrue();
    }

    @Test
    void withoutEnergyHeDiesThenComesBackWeak() {
        Energy tomb = Energy.of(1_000).afterDefeat(new Level(200));
        assertThat(tomb).isEqualTo(new Energy(0, LifeState.TOMB));
        assertThat(tomb.plus(500)).as("rest does not bring back to life").isEqualTo(tomb);
        assertThat(tomb.afterDefeat(new Level(1))).isEqualTo(tomb);

        Energy ghost = tomb.released();
        assertThat(ghost).isEqualTo(new Energy(0, LifeState.GHOST));
        assertThat(ghost.released()).isEqualTo(ghost);
        assertThat(ghost.resurrected()).isEqualTo(new Energy(1_000, LifeState.ALIVE));
        assertThat(Energy.FULL.resurrected()).isEqualTo(Energy.FULL);
        assertThat(Energy.FULL.released()).isEqualTo(Energy.FULL);
    }

    @Test
    void staysWithinItsLimits() {
        assertThat(Energy.of(9_990).plus(Long.MAX_VALUE / 2)).isEqualTo(Energy.FULL);
        assertThat(Energy.of(20_000)).isEqualTo(Energy.FULL);
        assertThatThrownBy(() -> new Energy(0, LifeState.ALIVE)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Energy(5, LifeState.GHOST)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Energy(-1, LifeState.TOMB)).isInstanceOf(IllegalArgumentException.class);
    }
}
