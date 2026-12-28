package fr.emu129.domain.fight;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.random.RandomGenerator;

import fr.emu129.domain.fight.SpellCasting.Event;
import fr.emu129.domain.spell.SpellEffect;

/** Où s'appliquent des effets : le combat, sa carte, ses dés, et ce qui sera montré aux joueurs. */
record EffectScene(Fight fight, FightGrid grid, RandomGenerator random, List<Event> events) {

    EffectScene {
        Objects.requireNonNull(fight, "fight");
        Objects.requireNonNull(grid, "grid");
        Objects.requireNonNull(random, "random");
        Objects.requireNonNull(events, "events");
    }

    /** Une scène où rien ne s'est encore passé. */
    static EffectScene of(Fight fight, FightGrid grid, RandomGenerator random) {
        return new EffectScene(fight, grid, random, new ArrayList<>());
    }

    /** Jet de ce lanceur : toujours au maximum sous Brokle, toujours au minimum sous Poisse. */
    int roll(long casterId, SpellEffect effect) {
        Optional<Buff.Effect.FixedRolls> fixed = fight.buffs(casterId).stream().map(Buff::effect)
                .filter(Buff.Effect.FixedRolls.class::isInstance).map(Buff.Effect.FixedRolls.class::cast)
                .reduce((first, last) -> last);
        if (fixed.isPresent()) {
            return fixed.get().maximized() ? effect.max() : effect.min();
        }
        return roll(effect);
    }

    /** Jet entre le minimum et le maximum de l'effet ; le minimum seul quand il n'y a pas de maximum. */
    int roll(SpellEffect effect) {
        int min = effect.min();
        int max = effect.max();
        return max > min ? min + random.nextInt(max - min + 1) : min;
    }
}
