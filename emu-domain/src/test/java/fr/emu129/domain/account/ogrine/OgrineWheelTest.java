package fr.emu129.domain.account.ogrine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.List;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.account.ogrine.OgrineWheel.Prize;

class OgrineWheelTest {

    private static final Prize COMMON = new Prize(10, 99);
    private static final Prize RARE = new Prize(1000, 1);
    private final OgrineWheel wheel = new OgrineWheel(List.of(COMMON, RARE));

    @Test
    void eachPrizeTakesItsShareOfTheRolls() {
        assertThat(wheel.prizeAt(0)).isEqualTo(COMMON);
        assertThat(wheel.prizeAt(98)).isEqualTo(COMMON);
        assertThat(wheel.prizeAt(99)).isEqualTo(RARE);
        assertThatIllegalArgumentException().isThrownBy(() -> wheel.prizeAt(100));
    }

    @Test
    void theChancesAddUpToAHundred() {
        assertThatIllegalArgumentException().isThrownBy(() -> new OgrineWheel(List.of(COMMON)))
                .withMessageContaining("99");
        assertThatIllegalArgumentException().isThrownBy(() -> new OgrineWheel(List.of(COMMON, RARE, RARE)));
    }

    @Test
    void aPrizeIsWorthSomethingAndCanBeWon() {
        assertThatIllegalArgumentException().isThrownBy(() -> new Prize(0, 1));
        assertThatIllegalArgumentException().isThrownBy(() -> new Prize(1, 0));
    }
}
