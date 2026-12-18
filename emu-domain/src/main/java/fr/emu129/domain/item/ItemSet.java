package fr.emu129.domain.item;

import java.text.Normalizer;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Une panoplie du client : son nom, ses objets dans l'ordre du client, et ses bonus selon le nombre d'objets portés.
 *
 * @param templateIds modèles des objets de la panoplie
 * @param bonuses     effets à valeur fixe, par nombre d'objets portés (2 ou plus)
 */
public record ItemSet(int id, String name, List<Integer> templateIds, Map<Integer, List<ItemEffect>> bonuses) {

    public ItemSet {
        Objects.requireNonNull(name, "name");
        templateIds = List.copyOf(templateIds);
        TreeMap<Integer, List<ItemEffect>> copy = new TreeMap<>();
        bonuses.forEach((count, effects) -> copy.put(count, List.copyOf(effects)));
        bonuses = Collections.unmodifiableMap(copy);
    }

    /** Panoplie sans bonus. */
    public ItemSet(int id, String name, List<Integer> templateIds) {
        this(id, name, templateIds, Map.of());
    }

    /** Bonus quand ce nombre d'objets de la panoplie est porté ; aucun pour un seul objet. */
    public List<ItemEffect> bonusFor(int wornCount) {
        return bonuses.getOrDefault(wornCount, List.of());
    }

    /** Le nom contient ce texte, sans tenir compte des majuscules ni des accents. */
    public boolean isNamed(String text) {
        return simplified(name).contains(simplified(text));
    }

    private static String simplified(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT)
                .strip();
    }
}
