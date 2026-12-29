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

    /** Les combattants debout que toucherait au moins un des effets du sort. */
    public static List<Fighter> reached(Fight fight, FightGrid grid, Fighter caster, SpellLevel spell, int targetCell) {
        return spell.effects().stream()
                .flatMap(effect -> SpellEffects.targets(fight, grid, caster, effect, targetCell).stream())
                .distinct().toList();
    }

    private static int expected(EffectKind kind, SpellEffect effect, Fighter caster, Fighter target) {
        int roll = (effect.min() + effect.max()) / 2;
        int damage = switch (kind) {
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
        return effect.chance() > 0 ? damage * effect.chance() / PERCENT : damage;
    }

    private static int resisted(int damage, Element element, Fighter target) {
        return FightFormulas.afterResistances(damage, element, target);
    }
}
