package fr.emu129.domain.character;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Prix des caractéristiques d'une classe, par paliers : plus une caractéristique est montée, plus le
 * point coûte cher. Sans palier connu, un point en donne un.
 */
public final class BoostCosts {

    public static final BoostCosts DEFAULT = new BoostCosts(Map.of());
    private static final Tier ONE_FOR_ONE = new Tier(0, 1, 1);

    private final Map<Characteristic, List<Tier>> tiers;

    private BoostCosts(Map<Characteristic, List<Tier>> tiers) {
        this.tiers = tiers;
    }

    public static BoostCosts of(Map<Characteristic, List<Tier>> tiers) {
        Map<Characteristic, List<Tier>> sorted = new EnumMap<>(Characteristic.class);
        tiers.forEach((characteristic, list) -> sorted.put(characteristic,
                list.stream().sorted(Comparator.comparingInt(Tier::from)).toList()));
        return new BoostCosts(sorted);
    }

    /** Le palier qui s'applique quand la caractéristique vaut déjà current. */
    public Tier tierFor(Characteristic characteristic, int current) {
        Tier found = ONE_FOR_ONE;
        for (Tier tier : tiers.getOrDefault(characteristic, List.of())) {
            if (tier.from() <= current) {
                found = tier;
            }
        }
        return found;
    }

    /** Les mêmes prix, sans jamais dépasser le premier palier. */
    public BoostCosts withoutTiers() {
        Map<Characteristic, List<Tier>> first = new EnumMap<>(Characteristic.class);
        tiers.forEach((characteristic, list) -> first.put(characteristic, list.stream().limit(1).toList()));
        return new BoostCosts(first);
    }

    /** Ce qu'il a fallu de points de caractéristiques pour monter de from à to. */
    public int between(Characteristic characteristic, int from, int to) {
        int cost = 0;
        for (int value = from; value < to;) {
            Tier tier = tierFor(characteristic, value);
            cost += tier.cost();
            value += tier.gain();
        }
        return cost;
    }

    /**
     * À partir de from points investis, cost points de caractéristiques donnent gain points.
     */
    public record Tier(int from, int cost, int gain) {
        public Tier {
            if (from < 0 || cost < 1 || gain < 1) {
                throw new IllegalArgumentException("Invalid tier: " + from + "/" + cost + "/" + gain);
            }
        }
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof BoostCosts costs && tiers.equals(costs.tiers);
    }

    @Override
    public int hashCode() {
        return Objects.hash(tiers);
    }
}
