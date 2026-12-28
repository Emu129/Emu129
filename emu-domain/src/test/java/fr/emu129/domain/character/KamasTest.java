package fr.emu129.domain.character;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class KamasTest {

    @Test
    void kamasAreNeverNegative() {
        assertThat(Kamas.ZERO.amount()).isZero();
        assertThatThrownBy(() -> new Kamas(-1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void gainedKamasAddUp() {
        assertThat(new Kamas(10).plus(5)).isEqualTo(new Kamas(15));
        assertThat(new Kamas(10).plus(0)).isEqualTo(new Kamas(10));
    }

    @Test
    void aFortuneNeverOverflows() {
        assertThat(new Kamas(Long.MAX_VALUE - 1).plus(1)).isEqualTo(new Kamas(Long.MAX_VALUE));
        assertThat(new Kamas(Long.MAX_VALUE - 1).plus(2)).isEqualTo(new Kamas(Long.MAX_VALUE));
        assertThat(new Kamas(Long.MAX_VALUE).plus(Long.MAX_VALUE)).isEqualTo(new Kamas(Long.MAX_VALUE));
    }

    @Test
    void spentKamasNeverGoBelowZero() {
        assertThat(new Kamas(10).minus(4)).isEqualTo(new Kamas(6));
        assertThat(new Kamas(10).minus(10)).isEqualTo(Kamas.ZERO);
        assertThat(new Kamas(10).minus(11)).isEqualTo(Kamas.ZERO);
        assertThat(new Kamas(10).minus(0)).isEqualTo(new Kamas(10));
    }

    @Test
    void aNegativeGainOrExpenseIsRefused() {
        assertThatThrownBy(() -> new Kamas(10).plus(-1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Kamas(10).minus(-1)).isInstanceOf(IllegalArgumentException.class);
    }
}
