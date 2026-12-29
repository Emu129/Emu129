package fr.emu129.domain.ai.core;

import java.util.Optional;

import fr.emu129.domain.fight.EffectKind;
import fr.emu129.domain.fight.Statistic;
import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.domain.spell.SpellLevel;

/** À quoi sert un sort, vu par l'IA ; un même sort n'a qu'un rôle, le premier qui lui va dans cet ordre. */
public enum SpellRole {

    /** Fait perdre de la vie tout de suite. */
    ATTACK,
    /** Rend de la vie, sans en faire perdre ni tuer sa cible. */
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
                && kind(effect).filter(EffectKind::hurts).isPresent())) {
            return ATTACK;
        }
        boolean kills = spell.effects().stream().anyMatch(SpellRole::kills);
        if (!kills && spell.effects().stream().anyMatch(effect -> kind(effect)
                .filter(kind -> kind instanceof EffectKind.Heal
                        || kind instanceof EffectKind.FixedHeal).isPresent())) {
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

    /** Cet effet tue sur le coup. */
    public static boolean kills(SpellEffect effect) {
        return kind(effect).filter(EffectKind.Kill.class::isInstance).isPresent();
    }

    private static Optional<EffectKind> kind(SpellEffect effect) {
        return EffectKind.of(effect.effectId());
    }

    private static boolean summons(EffectKind kind) {
        return kind instanceof EffectKind.Summon || kind instanceof EffectKind.Double;
    }

    private static Optional<SpellRole> lasting(EffectKind kind, SpellEffect effect) {
        if (boosts(kind)) {
            return Optional.of(BOOST);
        }
        if (harms(kind)) {
            // Un malus que le lanceur s'inflige seul n'affaiblit personne d'autre
            return effect.targets().onlyCaster() ? Optional.empty() : Optional.of(HINDER);
        }
        return kind instanceof EffectKind.Teleport || kind instanceof EffectKind.Pull
                ? Optional.of(MOVE) : Optional.empty();
    }

    private static boolean boosts(EffectKind kind) {
        return switch (kind) {
            case EffectKind.Modify modify -> modify.sign() > 0
                    && modify.statistic() != Statistic.CRITICAL_FAILURES;
            case EffectKind.FixedRolls rolls -> rolls.maximized();
            case EffectKind.Armor armor -> true;
            case EffectKind.Reflect reflect -> true;
            case EffectKind.ReflectSpells reflect -> true;
            case EffectKind.Invisibility invisibility -> true;
            case EffectKind.MultiplyDamage multiply -> true;
            case EffectKind.DodgeHits dodge -> true;
            case EffectKind.Punishment punishment -> true;
            default -> false;
        };
    }

    private static boolean harms(EffectKind kind) {
        return switch (kind) {
            case EffectKind.Modify modify -> modify.sign() < 0
                    || modify.statistic() == Statistic.CRITICAL_FAILURES;
            case EffectKind.FixedRolls rolls -> !rolls.maximized();
            case EffectKind.RemovePoints remove -> true;
            case EffectKind.StealPoints steal -> true;
            case EffectKind.StealStatistic steal -> true;
            case EffectKind.ActionPointPoison poison -> true;
            case EffectKind.SkipTurn skip -> true;
            case EffectKind.Erosion erosion -> true;
            case EffectKind.Dispel dispel -> true;
            case EffectKind.MarkPrey prey -> true;
            default -> kind.hurts();
        };
    }
}
