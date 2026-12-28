package fr.emu129.domain.chat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

class DiceTest {

    /** Rend toujours la borne haute, et note les bornes demandées. */
    private static final class HighestRoll extends Random {
        private static final long serialVersionUID = 1L;
        private final List<String> asked = new ArrayList<>();

        @Override
        public int nextInt(int origin, int bound) {
            asked.add(origin + ".." + bound);
            return bound - 1;
        }
    }

    @Test
    void fromOneToTenDiceOfTwoToAThousandFaces() {
        assertThat(new Dice(1, 2)).isEqualTo(new Dice(Dice.MIN_COUNT, Dice.MIN_FACES));
        assertThat(new Dice(10, 1000)).isEqualTo(new Dice(Dice.MAX_COUNT, Dice.MAX_FACES));
        assertThatThrownBy(() -> new Dice(0, 6)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Dice(11, 6)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Dice(1, 1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Dice(1, 1001)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void theRollIsTheSumOfEveryDie() {
        HighestRoll random = new HighestRoll();

        assertThat(new Dice(3, 6).roll(random)).isEqualTo(18);
        assertThat(random.asked).containsExactly("1..7", "1..7", "1..7");
    }

    @Test
    void aDieNeverShowsZero() {
        Random lowest = new Random() {
            private static final long serialVersionUID = 1L;

            @Override
            public int nextInt(int origin, int bound) {
                return origin;
            }
        };

        assertThat(new Dice(4, 20).roll(lowest)).isEqualTo(4);
    }
}
