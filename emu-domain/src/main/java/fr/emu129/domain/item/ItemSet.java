package fr.emu129.domain.item;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Panoplie : ses objets (modèles, dans l'ordre du client) et ses bonus selon le nombre d'objets portés.
 *
 * @param templateIds modèles des objets de la panoplie
 * @param bonuses     effets à valeur fixe, par nombre d'objets portés (2 ou plus)
 */
public record ItemSet(int id, String name, List<Integer> templateIds, Map<Integer, List<ItemEffect>> bonuses) {

    public ItemSet {
        Objects.requireNonNull(name, "name");
        if (id <= 0) {
            throw new IllegalArgumentException("Invalid item set " + id);
        }
        templateIds = List.copyOf(templateIds);
        TreeMap<Integer, List<ItemEffect>> copy = new TreeMap<>();
        bonuses.forEach((count, effects) -> copy.put(count, List.copyOf(effects)));
        bonuses = Collections.unmodifiableMap(copy);
    }

    /** Bonus quand ce nombre d'objets de la panoplie est porté ; aucun pour un seul objet. */
    public List<ItemEffect> bonusFor(int wornCount) {
        return bonuses.getOrDefault(wornCount, List.of());
    }
}
