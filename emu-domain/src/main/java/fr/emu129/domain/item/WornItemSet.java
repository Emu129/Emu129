package fr.emu129.domain.item;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Une panoplie dont le personnage porte au moins un objet.
 *
 * @param templateIds modèles portés de la panoplie, sans doublon (le client les montre dans sa fenêtre)
 */
public record WornItemSet(ItemSet set, List<Integer> templateIds) {

    public WornItemSet {
        Objects.requireNonNull(set, "set");
        templateIds = List.copyOf(templateIds);
    }

    /** Bonus apporté par le nombre d'objets portés. */
    public List<ItemEffect> bonus() {
        return set.bonusFor(templateIds.size());
    }

    /** Panoplies des objets portés, par identifiant de panoplie. */
    public static List<WornItemSet> of(Collection<Item> worn) {
        Map<Integer, ItemSet> sets = new TreeMap<>();
        Map<Integer, List<Integer>> templates = new TreeMap<>();
        for (Item item : worn) {
            item.template().itemSet().ifPresent(set -> {
                sets.putIfAbsent(set.id(), set);
                List<Integer> ids = templates.computeIfAbsent(set.id(), id -> new ArrayList<>());
                if (!ids.contains(item.template().id())) {
                    ids.add(item.template().id());
                }
            });
        }
        return sets.values().stream().map(set -> new WornItemSet(set, templates.get(set.id()))).toList();
    }
}
