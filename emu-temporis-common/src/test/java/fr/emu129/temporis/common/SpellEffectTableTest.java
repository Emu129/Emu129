package fr.emu129.temporis.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.spell.AreaOfEffect;
import fr.emu129.domain.spell.EffectTargets;
import fr.emu129.domain.spell.Spell;
import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.domain.spell.SpellLevel;

class SpellEffectTableTest {

    private static final EffectTargets ENEMIES = new EffectTargets(EffectTargets.NOT_ALLIES);
    private static final EffectTargets CASTER = new EffectTargets(EffectTargets.ONLY_CASTER);
    private static final SpellEffect RANGE = new SpellEffect(117, 2, 0, 0, -1, 0, "0d0+2", new AreaOfEffect('C', 2),
            CASTER);

    private final SpellEffectTable table = SpellEffectTable.read(SpellEffectTableTest.class, "spell_effects.csv");

    @Test
    void givesTheValuesOfEachRank() {
        assertThat(table.spells()).containsExactlyInAnyOrder(1, 2, 4, 5);
        assertThat(table.effects(1, 1)).containsExactly(damage(10, 14, "1d5+9"), RANGE);
        assertThat(table.effects(1, 2)).containsExactly(damage(20, 27, "1d8+19"), RANGE);
        assertThat(table.effects(3, 1)).isEmpty();
    }

    @Test
    void aCriticalHitOnlyRaisesDamage() {
        assertThat(table.criticalEffects(1, 1)).containsExactly(damage(12, 17, "1d6+11"), RANGE);
        assertThat(table.criticalEffects(2, 1)).as("nothing to raise").isEmpty();
    }

    @Test
    void aCriticalHitTakesItsOwnValuesWhenTheyAreGiven() {
        assertThat(table.effects(4, 2)).extracting(SpellEffect::effectId).containsExactly(115, 111);
        assertThat(table.criticalEffects(4, 2)).as("the action point is not given back").singleElement()
                .satisfies(effect -> {
                    assertThat(effect.param1()).isEqualTo(16);
                    assertThat(effect.area()).isEqualTo(new AreaOfEffect('C', 2));
                });
        assertThat(table.criticalEffects(4, 1)).singleElement().extracting(SpellEffect::area)
                .isEqualTo(new AreaOfEffect('C', 1));
    }

    @Test
    void anEffectCanBeKeptForCriticalHits() {
        assertThat(table.effects(5, 1)).extracting(SpellEffect::effectId).containsExactly(4);
        assertThat(table.criticalEffects(5, 1)).extracting(SpellEffect::effectId).containsExactly(4, 138);
    }

    @Test
    void refusesUnknownTargets() {
        SpellEffectTable broken = SpellEffectTable.read(SpellEffectTableTest.class, "broken_spell_effects.csv");
        assertThatIllegalArgumentException().isThrownBy(() -> broken.effects(1, 1)).withMessageContaining("nobody");
    }

    @Test
    void writesASpellAsTheClientReadsIt() {
        SpellLevel level = new SpellLevel(1, 1, 50, 3, new SpellLevel.CastRange(1, 4, true, false, true, false), 50,
                100, false, new SpellLevel.CastLimits(2, 0, 5), table.effects(1, 1), table.criticalEffects(1, 1),
                Set.of(), Set.of(18, 3));
        SpellLevel simple = new SpellLevel(1, 2, 100, 0, new SpellLevel.CastRange(0, 0, false, false, false, false), 0,
                0, false, SpellLevel.CastLimits.NONE, table.effects(2, 1), List.of(), Set.of(), Set.of());

        assertThat(SpellText.of(new Spell(1, "Le \"tir\"", List.of(level, simple)), "Fait mal.")).isEqualTo(
                "S[1] = {l1: [[[97, 10, 14, null, 0, 0, \"1d5+9\"], [117, 2, null, null, -1, 0, \"0d0+2\"]], "
                        + "[[97, 12, 17, null, 0, 0, \"1d6+11\"], [117, 2, null, null, -1, 0, \"0d0+2\"]], "
                        + "3, 1, 4, 50, 100, false, true, false, true, 0, 2, 0, 5, \"PaCcPaCc\", [], [3, 18], 50, false], "
                        + "l2: [[[138, 50, null, null, 3, 0, \"0d0+50\"]], null, "
                        + "0, 0, 0, 0, 0, false, false, false, false, 0, 0, 0, 0, \"Pa\", [], [], 100, false], "
                        + "d: \"Fait mal.\", n: \"Le \\\"tir\\\"\"};\n");
    }

    private static SpellEffect damage(int min, int max, String dice) {
        return new SpellEffect(97, min, max, 0, 0, 0, dice, AreaOfEffect.SINGLE_CELL, ENEMIES);
    }
}
