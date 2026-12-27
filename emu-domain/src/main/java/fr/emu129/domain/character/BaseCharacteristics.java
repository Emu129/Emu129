package fr.emu129.domain.character;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

import fr.emu129.domain.item.Stat;
import fr.emu129.domain.item.Stats;

/**
 * Ce que le personnage a gagné en investissant ses points et en lisant des parchemins, hors équipement. Nul par
 * défaut. La part des parchemins est comptée dans le total, et connue à part.
 */
public final class BaseCharacteristics {

    public static final BaseCharacteristics NONE = new BaseCharacteristics(
            new EnumMap<>(Characteristic.class), new EnumMap<>(Characteristic.class));

    private final Map<Characteristic, Integer> values;
    private final Map<Characteristic, Integer> scrolled;

    private BaseCharacteristics(EnumMap<Characteristic, Integer> values, EnumMap<Characteristic, Integer> scrolled) {
        this.values = values;
        this.scrolled = scrolled;
    }

    /** Sans aucun point de parchemin. */
    public static BaseCharacteristics of(Map<Characteristic, Integer> values) {
        return of(values, Map.of());
    }

    /**
     * @param values   valeurs totales, parchemins compris
     * @param scrolled part gagnée par parchemin, jamais plus que le total
     */
    public static BaseCharacteristics of(Map<Characteristic, Integer> values, Map<Characteristic, Integer> scrolled) {
        EnumMap<Characteristic, Integer> total = positive(values);
        EnumMap<Characteristic, Integer> fromScrolls = positive(scrolled);
        fromScrolls.forEach((characteristic, value) -> {
            if (value > total.getOrDefault(characteristic, 0)) {
                throw new IllegalArgumentException("More scroll points than " + characteristic + ": " + value);
            }
        });
        return new BaseCharacteristics(total, fromScrolls);
    }

    private static EnumMap<Characteristic, Integer> positive(Map<Characteristic, Integer> values) {
        EnumMap<Characteristic, Integer> copy = new EnumMap<>(Characteristic.class);
        values.forEach((characteristic, value) -> {
            if (value < 0) {
                throw new IllegalArgumentException("Negative " + characteristic + ": " + value);
            }
            if (value > 0) {
                copy.put(characteristic, value);
            }
        });
        return copy;
    }

    public int get(Characteristic characteristic) {
        return values.getOrDefault(characteristic, 0);
    }

    /** Part de {@link #get} gagnée par parchemin. */
    public int scrolled(Characteristic characteristic) {
        return scrolled.getOrDefault(characteristic, 0);
    }

    public BaseCharacteristics plus(Characteristic characteristic, int amount) {
        return of(sum(values, characteristic, amount), scrolled);
    }

    /** Des points gagnés par parchemin. */
    public BaseCharacteristics plusScrolled(Characteristic characteristic, int amount) {
        return of(sum(values, characteristic, amount), sum(scrolled, characteristic, amount));
    }

    /** Sans les points investis : il ne reste que ceux des parchemins. */
    public BaseCharacteristics onlyScrolled() {
        return of(scrolled, scrolled);
    }

    /** Aucune caractéristique au-dessus de cette valeur. */
    public BaseCharacteristics cappedAt(int highest) {
        return of(capped(values, highest), capped(scrolled, highest));
    }

    private static Map<Characteristic, Integer> capped(Map<Characteristic, Integer> values, int highest) {
        EnumMap<Characteristic, Integer> capped = new EnumMap<>(Characteristic.class);
        values.forEach((characteristic, value) -> capped.put(characteristic, Math.min(value, highest)));
        return capped;
    }

    private static Map<Characteristic, Integer> sum(Map<Characteristic, Integer> values,
                                                    Characteristic characteristic, int amount) {
        EnumMap<Characteristic, Integer> sum = new EnumMap<>(Characteristic.class);
        sum.putAll(values);
        sum.merge(characteristic, amount, Integer::sum);
        return sum;
    }

    public Stats toStats() {
        Map<Stat, Integer> stats = new EnumMap<>(Stat.class);
        values.forEach((characteristic, value) -> stats.put(characteristic.stat(), value));
        return Stats.of(stats);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof BaseCharacteristics base && values.equals(base.values)
                && scrolled.equals(base.scrolled);
    }

    @Override
    public int hashCode() {
        return Objects.hash(values, scrolled);
    }

    @Override
    public String toString() {
        return "BaseCharacteristics" + values + " scrolled " + scrolled;
    }
}
