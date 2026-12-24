package fr.emu129.domain.ai.core;

import java.util.Optional;

import fr.emu129.domain.fight.SpellCasting;
import fr.emu129.domain.fight.Statistic;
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
    /** Affaiblit l'ennemi (poison, malus, PA ou PM perdus, désenvoûtement) sans le blesser tout de suite. */
    HINDER,
    /** Rapproche les combattants : bond du lanceur, ou attirance de la cible. */
    MOVE,
    /** Rien de ce que l'IA sait utiliser. */
    OTHER;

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
        if (spell.effects().stream().anyMatch(effect -> kind(effect).filter(SpellRole::summons).isPresent())) {
            return SUMMON;
        }
        // Un sort à deux tranchants (bonus et contrecoup) sert à ce que fait son premier effet
        return spell.effects().stream().flatMap(effect -> kind(effect).flatMap(kind -> lasting(kind, effect)).stream())
                .findFirst().orElse(OTHER);
    }

    public boolean matches(SpellLevel spell) {
        return of(spell) == this;
    }

    private static Optional<SpellCasting.EffectKind> kind(SpellEffect effect) {
        return SpellCasting.EffectKind.of(effect.effectId());
    }

    private static boolean summons(SpellCasting.EffectKind kind) {
        return kind instanceof SpellCasting.EffectKind.Summon || kind instanceof SpellCasting.EffectKind.Double;
    }

    private static Optional<SpellRole> lasting(SpellCasting.EffectKind kind, SpellEffect effect) {
        if (boosts(kind)) {
            return Optional.of(BOOST);
        }
        if (harms(kind)) {
            // Un malus que le lanceur s'inflige seul n'affaiblit personne d'autre
            return effect.targets().onlyCaster() ? Optional.empty() : Optional.of(HINDER);
        }
        return kind instanceof SpellCasting.EffectKind.Teleport || kind instanceof SpellCasting.EffectKind.Pull
                ? Optional.of(MOVE) : Optional.empty();
    }

    private static boolean boosts(SpellCasting.EffectKind kind) {
        return switch (kind) {
            case SpellCasting.EffectKind.Modify modify -> modify.sign() > 0
                    && modify.statistic() != Statistic.CRITICAL_FAILURES;
            case SpellCasting.EffectKind.FixedRolls rolls -> rolls.maximized();
            case SpellCasting.EffectKind.Armor armor -> true;
            case SpellCasting.EffectKind.Reflect reflect -> true;
            case SpellCasting.EffectKind.ReflectSpells reflect -> true;
            case SpellCasting.EffectKind.Invisibility invisibility -> true;
            case SpellCasting.EffectKind.MultiplyDamage multiply -> true;
            case SpellCasting.EffectKind.DodgeHits dodge -> true;
            case SpellCasting.EffectKind.Punishment punishment -> true;
            default -> false;
        };
    }

    private static boolean harms(SpellCasting.EffectKind kind) {
        return switch (kind) {
            case SpellCasting.EffectKind.Modify modify -> modify.sign() < 0
                    || modify.statistic() == Statistic.CRITICAL_FAILURES;
            case SpellCasting.EffectKind.FixedRolls rolls -> !rolls.maximized();
            case SpellCasting.EffectKind.RemovePoints remove -> true;
            case SpellCasting.EffectKind.StealPoints steal -> true;
            case SpellCasting.EffectKind.StealStatistic steal -> true;
            case SpellCasting.EffectKind.ActionPointPoison poison -> true;
            case SpellCasting.EffectKind.SkipTurn skip -> true;
            case SpellCasting.EffectKind.Erosion erosion -> true;
            case SpellCasting.EffectKind.Dispel dispel -> true;
            default -> kind.hurts();
        };
    }
}
