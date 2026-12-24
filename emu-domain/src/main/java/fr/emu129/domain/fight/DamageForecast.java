package fr.emu129.domain.fight;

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
            SpellCasting.EffectKind.of(effect.effectId()).filter(SpellCasting.EffectKind::hurts).ifPresent(kind ->
                    SpellCasting.targets(fight, grid, caster, effect, targetCell).forEach(target ->
                            losses.merge(target.id(), expected(kind, effect, caster, target), Integer::sum)));
        }
        return losses;
    }

    /** Les combattants debout que toucherait au moins un des effets du sort. */
    public static List<Fighter> reached(Fight fight, FightGrid grid, Fighter caster, SpellLevel spell, int targetCell) {
        return spell.effects().stream()
                .flatMap(effect -> SpellCasting.targets(fight, grid, caster, effect, targetCell).stream())
                .distinct().toList();
    }

    private static int expected(SpellCasting.EffectKind kind, SpellEffect effect, Fighter caster, Fighter target) {
        int roll = (effect.min() + effect.max()) / 2;
        int damage = switch (kind) {
            case SpellCasting.EffectKind.Damage hit -> resisted(
                    FightFormulas.damage(roll, hit.element(), caster.stats()), hit.element(), target);
            case SpellCasting.EffectKind.LifeSteal steal -> resisted(
                    FightFormulas.damage(roll, steal.element(), caster.stats()), steal.element(), target);
            case SpellCasting.EffectKind.CasterLifeDamage hit -> resisted(caster.life() * roll / PERCENT,
                    hit.element(), target);
            case SpellCasting.EffectKind.MissingLifeDamage hit -> resisted(
                    Math.max(0, caster.maxLife() - caster.life()) * roll / PERCENT, hit.element(), target);
            case SpellCasting.EffectKind.PunishmentDamage hit -> resisted(
                    SpellCasting.punishmentDamage(caster.life(), caster.maxLife(), roll), Element.NEUTRAL, target);
            default -> roll;
        };
        return effect.chance() > 0 ? damage * effect.chance() / PERCENT : damage;
    }

    private static int resisted(int damage, Element element, Fighter target) {
        return FightFormulas.afterResistances(damage, element, target.resistances(), target.stats());
    }
}
