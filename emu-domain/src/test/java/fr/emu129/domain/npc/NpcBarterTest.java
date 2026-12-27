package fr.emu129.domain.npc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;

import org.junit.jupiter.api.Test;

class NpcBarterTest {

    private static final int FLOUR = 285;
    private static final int WATER = 311;
    private static final int BREAD = 468;

    private final NpcBarter barter = new NpcBarter(BREAD, 1, Map.of(FLOUR, 3, WATER, 2));

    @Test
    void theExactPriceBuysOneOrSeveralBarters() {
        assertThat(barter.timesPaidBy(Map.of(FLOUR, 3, WATER, 2))).hasValue(1);
        assertThat(barter.timesPaidBy(Map.of(FLOUR, 12, WATER, 8))).hasValue(4);
    }

    @Test
    void anythingMissingOrExtraIsRefused() {
        assertThat(barter.timesPaidBy(Map.of())).isEmpty();
        assertThat(barter.timesPaidBy(Map.of(FLOUR, 3))).isEmpty();
        assertThat(barter.timesPaidBy(Map.of(FLOUR, 1, WATER, 2))).isEmpty();
        assertThat(barter.timesPaidBy(Map.of(FLOUR, 4, WATER, 2))).isEmpty();
        assertThat(barter.timesPaidBy(Map.of(FLOUR, 6, WATER, 2))).isEmpty();
        assertThat(barter.timesPaidBy(Map.of(FLOUR, 3, WATER, 2, BREAD, 1))).isEmpty();
    }

    @Test
    void aBarterAsksForSomething() {
        assertThatThrownBy(() -> new NpcBarter(BREAD, 1, Map.of())).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new NpcBarter(BREAD, 0, Map.of(FLOUR, 1)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
