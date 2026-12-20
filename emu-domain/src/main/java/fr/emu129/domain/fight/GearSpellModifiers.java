package fr.emu129.domain.fight;

import java.util.List;

import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.SpellModifierEffect;
import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.domain.spell.SpellLevel;

/**
 * Les bonus de sort des objets de classe (effets 281 à 292) appliqués au niveau de sort que le joueur lancera :
 * portée, portée modifiable, dommages et soins en plus, coût en PA, délai de relance, coups critiques, lancer en
 * ligne et ligne de vue, nombre de lancers.
 */
public final class GearSpellModifiers {

    private static final int RANGE = 281;
    private static final int BOOSTABLE_RANGE = 282;
    private static final int DAMAGE = 283;
    private static final int HEAL = 284;
    private static final int ACTION_POINTS = 285;
    private static final int COOLDOWN = 286;
    private static final int CRITICAL_HITS = 287;
    private static final int NO_LINE = 288;
    private static final int NO_LINE_OF_SIGHT = 289;
    private static final int PER_TURN = 290;
    private static final int PER_TARGET = 291;
    private static final int FIXED_COOLDOWN = 292;

    private GearSpellModifiers() {
    }

    /** Le niveau de sort avec les bonus de ces effets d'équipement qui le visent. */
    public static SpellLevel apply(SpellLevel level, List<ItemEffect> gearEffects) {
        SpellLevel modified = level;
        for (ItemEffect effect : gearEffects) {
            if (SpellModifierEffect.is(effect.effectId()) && SpellModifierEffect.spellId(effect) == level.spellId()) {
                modified = modify(modified, effect.effectId(), SpellModifierEffect.value(effect));
            }
        }
        return modified;
    }

    private static SpellLevel modify(SpellLevel level, int effectId, int value) {
        SpellLevel.CastRange r = level.range();
        SpellLevel.CastLimits l = level.limits();
        return switch (effectId) {
            case RANGE -> withRange(level, new SpellLevel.CastRange(r.min(), r.max() + value, r.boostable(),
                    r.lineOnly(), r.lineOfSight(), r.freeCell()));
            case BOOSTABLE_RANGE -> withRange(level, new SpellLevel.CastRange(r.min(), r.max(), true, r.lineOnly(),
                    r.lineOfSight(), r.freeCell()));
            case NO_LINE -> withRange(level, new SpellLevel.CastRange(r.min(), r.max(), r.boostable(), false,
                    r.lineOfSight(), r.freeCell()));
            case NO_LINE_OF_SIGHT -> withRange(level, new SpellLevel.CastRange(r.min(), r.max(), r.boostable(),
                    r.lineOnly(), false, r.freeCell()));
            case DAMAGE -> withEffects(level, value, true);
            case HEAL -> withEffects(level, value, false);
            case ACTION_POINTS -> copy(level, Math.max(0, level.actionPoints() - value), level.range(),
                    level.criticalHitRate(), l, level.effects(), level.criticalEffects());
            case CRITICAL_HITS -> copy(level, level.actionPoints(), r, level.criticalHitRate() <= 0
                    ? 0 : Math.max(2, level.criticalHitRate() - value), l, level.effects(), level.criticalEffects());
            case COOLDOWN -> withLimits(level, new SpellLevel.CastLimits(l.perTurn(), l.perTarget(),
                    Math.max(0, l.cooldown() - value)));
            case FIXED_COOLDOWN -> withLimits(level, new SpellLevel.CastLimits(l.perTurn(), l.perTarget(), value));
            // 0 veut dire sans limite : un bonus de lancers ne crée pas de limite
            case PER_TURN -> withLimits(level, new SpellLevel.CastLimits(l.perTurn() > 0 ? l.perTurn() + value : 0,
                    l.perTarget(), l.cooldown()));
            case PER_TARGET -> withLimits(level, new SpellLevel.CastLimits(l.perTurn(),
                    l.perTarget() > 0 ? l.perTarget() + value : 0, l.cooldown()));
            default -> level;
        };
    }

    private static SpellLevel withRange(SpellLevel level, SpellLevel.CastRange range) {
        return copy(level, level.actionPoints(), range, level.criticalHitRate(), level.limits(), level.effects(),
                level.criticalEffects());
    }

    private static SpellLevel withLimits(SpellLevel level, SpellLevel.CastLimits limits) {
        return copy(level, level.actionPoints(), level.range(), level.criticalHitRate(), limits, level.effects(),
                level.criticalEffects());
    }

    /** Dommages (vols de vie compris) ou soins en plus sur chaque jet du sort, coups critiques compris. */
    private static SpellLevel withEffects(SpellLevel level, int value, boolean damage) {
        return copy(level, level.actionPoints(), level.range(), level.criticalHitRate(), level.limits(),
                boosted(level.effects(), value, damage), boosted(level.criticalEffects(), value, damage));
    }

    private static List<SpellEffect> boosted(List<SpellEffect> effects, int value, boolean damage) {
        return effects.stream().map(effect -> {
            int id = effect.effectId();
            boolean hit = id >= 91 && id <= 100;
            boolean heal = id == 108 || id == 81;
            if (effect.duration() != 0 || !(damage ? hit : heal)) {
                return effect;
            }
            return new SpellEffect(id, effect.param1() + value, effect.param2() > 0 ? effect.param2() + value : 0,
                    effect.param3(), effect.duration(), effect.chance(), effect.dice(), effect.area(),
                    effect.targets());
        }).toList();
    }

    private static SpellLevel copy(SpellLevel level, int actionPoints, SpellLevel.CastRange range, int criticalHitRate,
                                   SpellLevel.CastLimits limits, List<SpellEffect> effects,
                                   List<SpellEffect> criticalEffects) {
        return new SpellLevel(level.spellId(), level.grade(), level.requiredLevel(), actionPoints, range,
                criticalHitRate, level.criticalFailureRate(), level.criticalFailureEndsTurn(), limits, effects,
                criticalEffects, level.requiredStates(), level.forbiddenStates());
    }
}
