package fr.emu129.domain.fight;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.ToIntFunction;

import fr.emu129.domain.fight.SpellCasting.Event;

/** La vie gagnée ou perdue par un combattant, une fois tout calculé. */
final class LifeChanges {

    private final Fight fight;
    private final List<Event> events;

    LifeChanges(Fight fight, List<Event> events) {
        this.fight = Objects.requireNonNull(fight, "fight");
        this.events = Objects.requireNonNull(events, "events");
    }

    /** @return la vie rendue */
    int heal(Fighter target, int amount) {
        int healed = fight.heal(target.id(), amount);
        if (healed > 0) {
            events.add(new Event.LifeChanged(target.id(), healed));
        }
        return healed;
    }

    /** Vie perdue sans calcul ni élément : poussée, renvoi, don de vie. */
    int loseLife(Fighter target, int amount) {
        return loseLife(target, amount, Optional.empty());
    }

    /** Vie perdue sans calcul : ni caractéristiques, ni armure. */
    int loseLife(Fighter target, int amount, Optional<Element> element) {
        if (element.isPresent() && amount > 0 && fight.takeShelter(target.id())) {
            events.add(new Event.DamageReduced(target.id(), amount));
            events.add(new Event.BuffsRefreshed(target.id(), fight.buffs(target.id())));
            return 0;
        }
        int lost = fight.damage(target.id(), amount);
        events.add(new Event.LifeChanged(target.id(), -lost, element));
        if (lost > 0 && fight.fighter(target.id()).map(Fighter::dead).orElse(false)) {
            fell(target);
        }
        return lost;
    }

    static <T extends Buff.Effect> int total(Fight fight, long fighterId, Class<T> type, ToIntFunction<T> amount) {
        return fight.buffs(fighterId).stream().map(Buff::effect).filter(type::isInstance).map(type::cast)
                .mapToInt(amount).sum();
    }

    /** Hors de combat d'un coup, avec ses invocations. */
    void kill(Fighter target) {
        fight.kill(target.id());
        fell(target);
    }

    private void fell(Fighter target) {
        events.add(new Event.Died(target.id()));
        fight.dropSummonsOf(target.id()).forEach(summon -> events.add(new Event.Died(summon)));
    }
}
