package fr.emu129.domain.bot;

import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.random.RandomGenerator;

/** Tirage au sort où chaque choix a son poids. */
public final class WeightedChoice {

    private WeightedChoice() {
    }

    /** Rien si aucun choix ne pèse. */
    public static <T> Optional<T> among(Map<T, Integer> weights, RandomGenerator random) {
        int total = weights.values().stream().mapToInt(Integer::intValue).sum();
        if (total <= 0) {
            return Optional.empty();
        }
        int drawn = random.nextInt(total);
        Iterator<Map.Entry<T, Integer>> entries = weights.entrySet().iterator();
        Map.Entry<T, Integer> entry = entries.next();
        while (drawn >= entry.getValue()) {
            drawn -= entry.getValue();
            entry = entries.next();
        }
        return Optional.of(entry.getKey());
    }
}
