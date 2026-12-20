package fr.emu129.domain.item;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

class SpellBoostTest {

    @Test
    void bonusesOfTheSameSpellAddUpAndFlagsCountOnce() {
        List<SpellBoost> boosts = SpellBoost.of(List.of(SpellModifierEffect.of(281, 141, 1),
                SpellModifierEffect.of(281, 141, 2), SpellModifierEffect.of(289, 141, 0),
                SpellModifierEffect.of(289, 141, 1), SpellModifierEffect.of(283, 145, 10), ItemEffect.fixed(118, 5)));

        assertThat(boosts).containsExactly(new SpellBoost(281, 141, 3), new SpellBoost(289, 141, 1),
                new SpellBoost(283, 145, 10));
    }
}
