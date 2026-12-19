package fr.emu129.domain.spell;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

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
}
