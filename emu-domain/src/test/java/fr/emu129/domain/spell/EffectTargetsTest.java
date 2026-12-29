package fr.emu129.domain.spell;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.alignment.Alignment;

class EffectTargetsTest {

    @Test
    void withoutFlagsEveryoneIsHit() {
        assertThat(EffectTargets.ANYONE.accepts(true, true, false)).isTrue();
        assertThat(EffectTargets.ANYONE.accepts(false, false, true)).isTrue();
    }

    @Test
    void eachFlagLeavesOutItsFighters() {
        EffectTargets alliesOnly = new EffectTargets(EffectTargets.NOT_ENEMIES);
        assertThat(alliesOnly.accepts(true, true, false)).isTrue();
        assertThat(alliesOnly.accepts(false, false, false)).isFalse();

        EffectTargets enemiesOnly = new EffectTargets(EffectTargets.NOT_ALLIES | EffectTargets.NOT_CASTER);
        assertThat(enemiesOnly.accepts(true, true, false)).isFalse();
        assertThat(enemiesOnly.accepts(false, true, false)).isFalse();
        assertThat(enemiesOnly.accepts(false, false, false)).isTrue();

        EffectTargets summons = new EffectTargets(EffectTargets.ONLY_SUMMONS);
        assertThat(summons.accepts(false, true, true)).isTrue();
        assertThat(summons.accepts(false, true, false)).isFalse();

        EffectTargets others = new EffectTargets(EffectTargets.NOT_CASTER | EffectTargets.NOT_SUMMONS);
        assertThat(others.accepts(false, true, false)).isTrue();
        assertThat(others.accepts(true, true, false)).isFalse();
        assertThat(others.accepts(false, true, true)).isFalse();

        EffectTargets caster = new EffectTargets(EffectTargets.ONLY_CASTER);
        assertThat(caster.onlyCaster()).isTrue();
        assertThat(caster.accepts(true, true, false)).isTrue();
        assertThat(caster.accepts(false, true, false)).isFalse();
    }

    @Test
    void aNegativeMaskIsRefused() {
        assertThatThrownBy(() -> new EffectTargets(-1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void someEffectsWaitForTheirRound() {
        EffectTargets odd = new EffectTargets(EffectTargets.ODD_ROUNDS);
        EffectTargets even = new EffectTargets(EffectTargets.EVEN_ROUNDS);
        assertThat(odd.acceptsRound(1)).isTrue();
        assertThat(odd.acceptsRound(2)).isFalse();
        assertThat(even.acceptsRound(1)).isFalse();
        assertThat(even.acceptsRound(2)).isTrue();
        assertThat(EffectTargets.ANYONE.acceptsRound(1)).isTrue();
        assertThat(EffectTargets.ANYONE.acceptsRound(2)).isTrue();
    }

    @Test
    void someEffectsDependOnTheCityOfTheirCaster() {
        assertThat(citiesOf(EffectTargets.BONTARIAN)).containsExactly(Alignment.BONTA);
        assertThat(citiesOf(EffectTargets.BRAKMARIAN)).containsExactly(Alignment.BRAKMAR);
        assertThat(citiesOf(EffectTargets.OF_NO_CITY)).containsExactly(Alignment.NEUTRAL, Alignment.MERCENARY);
        assertThat(citiesOf(0)).containsExactly(Alignment.values());
    }

    private static List<Alignment> citiesOf(int mask) {
        return Arrays.stream(Alignment.values()).filter(new EffectTargets(mask)::acceptsCasterOf).toList();
    }

    @Test
    void targetsAndConditionsAddUp() {
        EffectTargets both = new EffectTargets(EffectTargets.NOT_ALLIES)
                .and(new EffectTargets(EffectTargets.NOT_ALLIES | EffectTargets.ODD_ROUNDS));
        assertThat(both).isEqualTo(new EffectTargets(EffectTargets.NOT_ALLIES + EffectTargets.ODD_ROUNDS));
    }

    @Test
    void someEffectsDependOnCards() {
        assertThat(handsOf(EffectTargets.PAIR)).containsExactly(CardCombination.PAIR);
        assertThat(handsOf(EffectTargets.TWO_PAIRS)).containsExactly(CardCombination.TWO_PAIRS);
        assertThat(handsOf(EffectTargets.THREE_OF_A_KIND)).containsExactly(CardCombination.THREE_OF_A_KIND);
        assertThat(handsOf(EffectTargets.FOUR_OF_A_KIND)).containsExactly(CardCombination.FOUR_OF_A_KIND);
        assertThat(handsOf(0)).containsExactly(CardCombination.values());
    }

    private static List<CardCombination> handsOf(int mask) {
        return Arrays.stream(CardCombination.values()).filter(new EffectTargets(mask)::acceptsCards).toList();
    }

    @Test
    void aHandIsWorthItsBestCombination() {
        assertThat(CardCombination.of(List.of())).isEqualTo(CardCombination.NOTHING);
        assertThat(CardCombination.of(List.of(1, 2, 3, 4))).isEqualTo(CardCombination.NOTHING);
        assertThat(CardCombination.of(List.of(1, 2, 1))).isEqualTo(CardCombination.PAIR);
        assertThat(CardCombination.of(List.of(1, 2, 1, 2))).isEqualTo(CardCombination.TWO_PAIRS);
        assertThat(CardCombination.of(List.of(3, 3, 1, 3))).isEqualTo(CardCombination.THREE_OF_A_KIND);
        assertThat(CardCombination.of(List.of(4, 4, 4, 4))).isEqualTo(CardCombination.FOUR_OF_A_KIND);
    }

    @Test
    void someEffectsDependOnTheWoundsOfTheirCaster() {
        assertThat(woundsOf(EffectTargets.UNHURT)).containsExactly(0);
        assertThat(woundsOf(EffectTargets.HURT)).containsExactly(1);
        assertThat(woundsOf(EffectTargets.WOUNDED)).containsExactly(2);
        assertThat(woundsOf(EffectTargets.DYING)).containsExactly(3);
        assertThat(woundsOf(0)).containsExactly(0, 1, 2, 3);
    }

    private static List<Integer> woundsOf(int mask) {
        return List.of(0, 1, 2, 3).stream().filter(new EffectTargets(mask)::acceptsWounds).toList();
    }
}
