package fr.emu129.domain.fight;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.domain.spell.SpellLevel;

/** Ce qu'un sort ferait perdre à chacun s'il partait maintenant, en moyenne et sans coup critique ; ne lance rien. */
public final class DamageForecast {

    private static final int PERCENT = 100;

    private DamageForecast() {
    }

    /** Dommages immédiats attendus, par combattant touché, alliés et lanceur compris. */
    public static Map<Long, Integer> of(Fight fight, FightGrid grid, Fighter caster, SpellLevel spell, int targetCell) {
        Map<Long, Integer> losses = new HashMap<>();
        for (SpellEffect effect : spell.effects()) {
            if (effect.duration() != 0) {
                continue;
            }
            EffectKind.of(effect.effectId()).map(known -> known.castBy(caster.stats())).filter(EffectKind::hurts)
                    .ifPresent(kind ->
                    SpellEffects.targets(fight, grid, caster, effect, targetCell).forEach(target ->
                            losses.merge(target.id(), expected(kind, effect, caster, target), Integer::sum)));
        }
        return losses;
    }

    /**
     * Le plus que ce sort puisse faire perdre à chacun : meilleur jet, coup critique compris, effets au hasard tous
     * partis, et poussées arrêtées par un obstacle. Un effet qui tue vaut la vie de sa cible.
     */
    public static Map<Long, Integer> highest(Fight fight, FightGrid grid, Fighter caster, SpellLevel spell,
                                             int targetCell) {
        Map<Long, Integer> highest = new HashMap<>();
        for (List<SpellEffect> effects : List.of(spell.effects(), spell.criticalEffects())) {
            Map<Long, Integer> losses = new HashMap<>();
            for (SpellEffect effect : effects) {
                if (effect.duration() == 0) {
                    EffectKind.of(effect.effectId()).map(known -> known.castBy(caster.stats()))
                            .filter(DamageForecast::takesLife).ifPresent(kind ->
                            SpellEffects.targets(fight, grid, caster, effect, targetCell).forEach(target ->
                                    losses.merge(target.id(), highest(kind, effect, caster, target), Integer::sum)));
                }
            }
            losses.forEach((id, loss) -> highest.merge(id, loss, Math::max));
        }
        return highest;
    }

    private static boolean takesLife(EffectKind kind) {
        return kind.hurts() || kind instanceof EffectKind.Kill || kind instanceof EffectKind.KillAndSummon
                || kind instanceof EffectKind.Push || kind instanceof EffectKind.PushTowardTarget;
    }

    private static int highest(EffectKind kind, SpellEffect effect, Fighter caster, Fighter target) {
        return switch (kind) {
            case EffectKind.Kill _, EffectKind.KillAndSummon _ -> target.life();
            case EffectKind.Push _, EffectKind.PushTowardTarget _ ->
                    FightFormulas.highestPushDamage(effect.param1(), caster.level());
            default -> rolled(kind, Math.max(effect.min(), effect.max()), caster, target);
        };
    }

    /** Les combattants debout que toucherait au moins un des effets du sort. */
    public static List<Fighter> reached(Fight fight, FightGrid grid, Fighter caster, SpellLevel spell, int targetCell) {
        return spell.effects().stream()
                .flatMap(effect -> SpellEffects.targets(fight, grid, caster, effect, targetCell).stream())
                .distinct().toList();
    }

    private static int expected(EffectKind kind, SpellEffect effect, Fighter caster, Fighter target) {
        int damage = rolled(kind, (effect.min() + effect.max()) / 2, caster, target);
        return effect.chance() > 0 ? damage * effect.chance() / PERCENT : damage;
    }

    private static int rolled(EffectKind kind, int roll, Fighter caster, Fighter target) {
        return switch (kind) {
            case EffectKind.Damage hit -> resisted(
                    FightFormulas.damage(roll, hit.element(), caster.stats()), hit.element(), target);
            case EffectKind.LifeSteal steal -> resisted(
                    FightFormulas.damage(roll, steal.element(), caster.stats()), steal.element(), target);
            case EffectKind.LeechDamage leech -> resisted(
                    FightFormulas.damage(roll, leech.element(), caster.stats()), leech.element(), target);
            case EffectKind.CasterLifeDamage hit -> resisted(caster.life() * roll / PERCENT,
                    hit.element(), target);
            case EffectKind.MissingLifeDamage hit -> resisted(
                    Math.max(0, caster.maxLife() - caster.life()) * roll / PERCENT, hit.element(), target);
            case EffectKind.FixedDamage hit -> resisted(roll, hit.element(), target);
            case EffectKind.EveryElementDamage hit -> Arrays.stream(Element.values())
                    .mapToInt(element -> resisted(roll, element, target)).sum();
            case EffectKind.PunishmentDamage hit -> resisted(
                    SpellCasting.punishmentDamage(caster.life(), caster.maxLife(), roll), Element.NEUTRAL, target);
            default -> roll;
        };
    }

    private static int resisted(int damage, Element element, Fighter target) {
        return FightFormulas.afterResistances(damage, element, target);
    }
}
