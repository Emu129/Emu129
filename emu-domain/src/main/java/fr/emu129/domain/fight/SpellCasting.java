package fr.emu129.domain.fight;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.random.RandomGenerator;

import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.domain.spell.SpellLevel;

/**
 * Lance un sort dans un combat : vérifie qu'il peut partir, tire le coup critique ou l'échec critique, puis
 * applique ses effets immédiats (dégâts, vol de vie, soins) à tous les combattants debout dans chaque zone,
 * alliés compris, comme en 1.29.
 *
 * <p>Les effets qui durent (poisons, bonus, retraits de PA ou de PM, états) et les déplacements (poussée,
 * téléportation) ne sont pas encore appliqués.
 */
public final class SpellCasting {

    private static final int PERCENT = 100;

    private SpellCasting() {
    }

    public static Outcome cast(Fight fight, FightGrid grid, long casterId, int spellId, int targetCell,
                               RandomGenerator random) {
        Objects.requireNonNull(fight, "fight");
        Objects.requireNonNull(grid, "grid");
        Objects.requireNonNull(random, "random");
        Optional<CastRefusal> refusal = fight.castRefusal(casterId, spellId, targetCell, grid);
        if (refusal.isPresent()) {
            return new Outcome.Refused(refusal.get());
        }
        Fighter caster = fight.fighter(casterId).orElseThrow();
        SpellLevel level = caster.spell(spellId).orElseThrow();
        fight.recordCast(casterId, level, targetCell);
        if (level.criticalFailureRate() > 0 && random.nextInt(level.criticalFailureRate()) == 0) {
            return new Outcome.Cast(level, targetCell, Kind.CRITICAL_FAILURE, List.of(),
                    level.criticalFailureEndsTurn());
        }
        int criticalRate = FightFormulas.criticalRate(level.criticalHitRate(), caster.stats());
        boolean critical = criticalRate > 0 && random.nextInt(criticalRate) == 0;
        List<SpellEffect> effects = critical && !level.criticalEffects().isEmpty()
                ? level.criticalEffects() : level.effects();
        List<Event> events = new ArrayList<>();
        for (SpellEffect effect : effects) {
            if (effect.chance() > 0 && random.nextInt(PERCENT) >= effect.chance()) {
                continue;
            }
            apply(fight, grid, caster, effect, targetCell, random, events);
        }
        return new Outcome.Cast(level, targetCell, critical ? Kind.CRITICAL_HIT : Kind.NORMAL, events, false);
    }

    private static void apply(Fight fight, FightGrid grid, Fighter caster, SpellEffect effect, int targetCell,
                              RandomGenerator random, List<Event> events) {
        Optional<EffectKind> kind = EffectKind.of(effect.effectId());
        if (kind.isEmpty() || effect.duration() > 0) {
            return;
        }
        List<Fighter> targets = grid.area(effect.area(), caster.cellId(), targetCell).stream()
                .map(fight::fighterAt).flatMap(Optional::stream).toList();
        for (Fighter target : targets) {
            int roll = roll(effect, random);
            switch (kind.get()) {
                case EffectKind.Damage damage -> hurt(fight, caster, target, damage.element(), roll, false, events);
                case EffectKind.LifeSteal steal -> hurt(fight, caster, target, steal.element(), roll, true, events);
                case EffectKind.Heal heal -> {
                    int healed = fight.heal(target.id(), FightFormulas.heal(roll, caster.stats()));
                    if (healed > 0) {
                        events.add(new Event.LifeChanged(target.id(), healed));
                    }
                }
            }
        }
    }

    private static void hurt(Fight fight, Fighter caster, Fighter target, Element element, int roll,
                             boolean steal, List<Event> events) {
        Fighter current = fight.fighter(target.id()).orElse(target);
        if (current.dead()) {
            return;
        }
        int dealt = FightFormulas.afterResistances(FightFormulas.damage(roll, element, caster.stats()), element,
                current.resistances(), current.stats());
        int lost = fight.damage(current.id(), dealt);
        events.add(new Event.LifeChanged(current.id(), -lost));
        if (fight.fighter(current.id()).map(Fighter::dead).orElse(false)) {
            events.add(new Event.Died(current.id()));
        }
        if (steal && lost / 2 > 0) {
            int healed = fight.heal(caster.id(), lost / 2);
            if (healed > 0) {
                events.add(new Event.LifeChanged(caster.id(), healed));
            }
        }
    }

    /** Jet entre le minimum et le maximum de l'effet ; le minimum seul quand il n'y a pas de maximum. */
    static int roll(SpellEffect effect, RandomGenerator random) {
        int min = effect.min();
        int max = effect.max();
        return max > min ? min + random.nextInt(max - min + 1) : min;
    }

    public enum Kind {
        NORMAL,
        CRITICAL_HIT,
        CRITICAL_FAILURE
    }

    /** Ce que le lancer a fait. */
    public sealed interface Outcome {

        record Refused(CastRefusal reason) implements Outcome {
            public Refused {
                Objects.requireNonNull(reason, "reason");
            }
        }

        /** @param endsTurn un échec critique de ce sort termine le tour du lanceur */
        record Cast(SpellLevel level, int targetCell, Kind kind, List<Event> events, boolean endsTurn)
                implements Outcome {
            public Cast {
                Objects.requireNonNull(level, "level");
                Objects.requireNonNull(kind, "kind");
                events = List.copyOf(events);
            }
        }
    }

    /** Un changement à montrer aux joueurs, dans l'ordre où il s'est produit. */
    public sealed interface Event {

        /** @param delta vie gagnée (positive) ou perdue (négative) */
        record LifeChanged(long fighterId, int delta) implements Event {
        }

        record Died(long fighterId) implements Event {
        }
    }

    /** Les effets immédiats que le combat sait appliquer, par numéro d'effet du client. */
    sealed interface EffectKind {

        record Damage(Element element) implements EffectKind {
        }

        record LifeSteal(Element element) implements EffectKind {
        }

        record Heal() implements EffectKind {
        }

        static Optional<EffectKind> of(int effectId) {
            return Optional.ofNullable(switch (effectId) {
                case 91 -> new LifeSteal(Element.WATER);
                case 92 -> new LifeSteal(Element.EARTH);
                case 93 -> new LifeSteal(Element.AIR);
                case 94 -> new LifeSteal(Element.FIRE);
                case 95 -> new LifeSteal(Element.NEUTRAL);
                case 96 -> new Damage(Element.WATER);
                case 97 -> new Damage(Element.EARTH);
                case 98 -> new Damage(Element.AIR);
                case 99 -> new Damage(Element.FIRE);
                case 100 -> new Damage(Element.NEUTRAL);
                case 81, 108 -> new Heal();
                default -> null;
            });
        }
    }
}
