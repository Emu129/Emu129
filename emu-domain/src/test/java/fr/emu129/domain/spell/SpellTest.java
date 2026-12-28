package fr.emu129.domain.spell;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

class SpellTest {

    private static SpellLevel level(int spellId, int grade) {
        return new SpellLevel(spellId, grade, 1, 3, new SpellLevel.CastRange(0, 8, false, false, false, false), 0, 0,
                false, SpellLevel.CastLimits.NONE, List.of(), List.of(), Set.of(), Set.of());
    }

    private static final Spell PRESSURE = new Spell(141, "Pression", List.of(level(141, 1), level(141, 2)));

    @Test
    void aLevelIsFoundByItsGrade() {
        assertThat(PRESSURE.level(1)).contains(level(141, 1));
        assertThat(PRESSURE.level(2)).contains(level(141, 2));
        assertThat(PRESSURE.level(0)).isEmpty();
        assertThat(PRESSURE.level(3)).isEmpty();
        assertThat(PRESSURE.maxLevel()).isEqualTo(2);
        assertThat(PRESSURE.animation()).isEqualTo(SpellAnimation.NONE);
    }

    @Test
    void theLevelsComeInOrderFromTheFirst() {
        assertThatThrownBy(() -> new Spell(141, "Pression", List.of(level(141, 2), level(141, 1))))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Spell(141, "Pression", List.of(level(141, 2))))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Spell(141, "Pression", List.of(level(141, 1), level(141, 3))))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void theLevelsBelongToTheSpell() {
        assertThatThrownBy(() -> new Spell(141, "Pression", List.of(level(142, 1))))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aSpellMayHaveNoLevelYet() {
        assertThat(new Spell(141, "Pression", List.of()).maxLevel()).isZero();
        assertThat(new Spell(141, "Pression", List.of()).level(1)).isEmpty();
    }
}
