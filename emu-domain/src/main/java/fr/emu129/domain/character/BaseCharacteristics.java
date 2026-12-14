package fr.emu129.domain.character;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

import fr.emu129.domain.item.Stat;
import fr.emu129.domain.item.Stats;

/** Ce que le personnage a gagné en investissant ses points, hors équipement. Nul par défaut. */
public final class BaseCharacteristics {

    public static final BaseCharacteristics NONE = new BaseCharacteristics(new EnumMap<>(Characteristic.class));

    private final Map<Characteristic, Integer> values;

    private BaseCharacteristics(EnumMap<Characteristic, Integer> values) {
        this.values = values;
    }

    public static BaseCharacteristics of(Map<Characteristic, Integer> values) {
        EnumMap<Characteristic, Integer> copy = new EnumMap<>(Characteristic.class);
        values.forEach((characteristic, value) -> {
            if (value < 0) {
                throw new IllegalArgumentException("Negative " + characteristic + ": " + value);
            }
            if (value > 0) {
                copy.put(characteristic, value);
            }
        });
        return new BaseCharacteristics(copy);
    }

    public int get(Characteristic characteristic) {
        return values.getOrDefault(characteristic, 0);
    }

    public BaseCharacteristics plus(Characteristic characteristic, int amount) {
        EnumMap<Characteristic, Integer> sum = new EnumMap<>(Characteristic.class);
        sum.putAll(values);
        sum.merge(characteristic, amount, Integer::sum);
        return of(sum);
    }

    public Stats toStats() {
        Map<Stat, Integer> stats = new EnumMap<>(Stat.class);
        values.forEach((characteristic, value) -> stats.put(characteristic.stat(), value));
        return Stats.of(stats);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof BaseCharacteristics base && values.equals(base.values);
    }

    @Override
    public int hashCode() {
        return Objects.hash(values);
    }

    @Override
    public String toString() {
        return "BaseCharacteristics" + values;
    }
}
