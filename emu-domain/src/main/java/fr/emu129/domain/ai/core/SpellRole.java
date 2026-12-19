package fr.emu129.domain.ai.core;

import java.util.Optional;

import fr.emu129.domain.fight.SpellCasting;
import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.domain.spell.SpellLevel;

/** À quoi sert un sort, vu par l'IA ; un même sort n'a qu'un rôle, le premier qui lui va dans cet ordre. */
public enum SpellRole {

    /** Fait perdre de la vie tout de suite. */
    ATTACK,
    /** Rend de la vie, sans en faire perdre. */
    HEAL,
    /** Invoque une créature. */
    SUMMON,
    /** Donne un bonus (caractéristique, armure, renvoi) sans rien faire perdre. */
    BOOST,
    /** Rien de ce que l'IA sait utiliser. */
    OTHER;

    private static final int SUMMON_EFFECT = 181;

    public static SpellRole of(SpellLevel spell) {
        if (spell.effects().stream().anyMatch(effect -> effect.duration() == 0
                && kind(effect).filter(SpellCasting.EffectKind::hurts).isPresent())) {
            return ATTACK;
        }
        if (spell.effects().stream().anyMatch(effect -> kind(effect)
                .filter(kind -> kind instanceof SpellCasting.EffectKind.Heal
                        || kind instanceof SpellCasting.EffectKind.FixedHeal).isPresent())) {
            return HEAL;
        }
        if (spell.effects().stream().anyMatch(effect -> effect.effectId() == SUMMON_EFFECT)) {
            return SUMMON;
        }
        boolean boosts = spell.effects().stream().anyMatch(effect -> kind(effect).filter(SpellRole::boosts).isPresent());
        boolean harms = spell.effects().stream().anyMatch(effect -> kind(effect).filter(SpellRole::harms).isPresent());
        return boosts && !harms ? BOOST : OTHER;
    }

    public boolean matches(SpellLevel spell) {
        return of(spell) == this;
    }

    private static Optional<SpellCasting.EffectKind> kind(SpellEffect effect) {
        return SpellCasting.EffectKind.of(effect.effectId());
    }

    private static boolean boosts(SpellCasting.EffectKind kind) {
        return kind instanceof SpellCasting.EffectKind.Modify modify && modify.sign() > 0
                || kind instanceof SpellCasting.EffectKind.Armor || kind instanceof SpellCasting.EffectKind.Reflect;
    }

    private static boolean harms(SpellCasting.EffectKind kind) {
        return kind.hurts() || kind instanceof SpellCasting.EffectKind.Modify modify && modify.sign() < 0
                || kind instanceof SpellCasting.EffectKind.RemovePoints
                || kind instanceof SpellCasting.EffectKind.StealPoints
                || kind instanceof SpellCasting.EffectKind.SkipTurn || kind instanceof SpellCasting.EffectKind.Kill
                || kind instanceof SpellCasting.EffectKind.SelfDamage;
    }
}
