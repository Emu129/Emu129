package fr.emu129.domain.job;

import java.util.Map;
import java.util.TreeMap;

/**
 * Une recette d'atelier.
 *
 * @param templateId  l'objet fabriqué
 * @param ingredients quantité de chaque modèle d'objet
 */
public record Recipe(int templateId, Map<Integer, Integer> ingredients) {

    public Recipe {
        ingredients = Map.copyOf(ingredients);
    }

    /** Ce qui manque pour en fabriquer autant, quand on possède déjà ceci. */
    public Map<Integer, Integer> missingFor(int times, Map<Integer, Integer> owned) {
        Map<Integer, Integer> missing = new TreeMap<>();
        ingredients.forEach((template, quantity) -> {
            int lacking = quantity * times - owned.getOrDefault(template, 0);
            if (lacking > 0) {
                missing.put(template, lacking);
            }
        });
        return missing;
    }
}
