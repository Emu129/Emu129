package fr.emu129.domain.item;

import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/** Valeurs de caractéristiques, nulles par défaut. */
public final class Stats {

    public static final Stats NONE = new Stats(new EnumMap<>(Stat.class));

    private final Map<Stat, Integer> values;

    private Stats(EnumMap<Stat, Integer> values) {
        this.values = values;
    }

    public static Stats of(Map<Stat, Integer> values) {
        EnumMap<Stat, Integer> copy = new EnumMap<>(Stat.class);
        values.forEach((stat, value) -> {
            if (value != 0) {
                copy.put(stat, value);
            }
        });
        return new Stats(copy);
    }

    /** Somme des effets de caractéristique d'une liste d'effets. */
    public static Stats fromEffects(Collection<ItemEffect> effects) {
        EnumMap<Stat, Integer> sum = new EnumMap<>(Stat.class);
        for (ItemEffect effect : effects) {
            StatEffect.fromEffectId(effect.effectId())
                    .ifPresent(stat -> sum.merge(stat.stat(), stat.contribution(effect.min()), Integer::sum));
        }
        return of(sum);
    }

    public int get(Stat stat) {
        return values.getOrDefault(stat, 0);
    }

    public Stats plus(Stats other) {
        EnumMap<Stat, Integer> sum = new EnumMap<>(Stat.class);
        sum.putAll(values);
        other.values.forEach((stat, value) -> sum.merge(stat, value, Integer::sum));
        return of(sum);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Stats stats && values.equals(stats.values);
    }

    @Override
    public int hashCode() {
        return Objects.hash(values);
    }

    @Override
    public String toString() {
        return "Stats" + values;
    }
}
