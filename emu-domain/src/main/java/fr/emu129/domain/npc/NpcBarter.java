package fr.emu129.domain.npc;

import java.util.Map;
import java.util.OptionalInt;

/**
 * Troc d'un PNJ : ces objets contre un autre.
 *
 * @param itemTemplateId objet que le PNJ donne
 * @param quantity       exemplaires qu'il en donne à chaque troc
 * @param cost           exemplaires demandés de chaque modèle d'objet
 */
public record NpcBarter(int itemTemplateId, int quantity, Map<Integer, Integer> cost) {

    public NpcBarter {
        cost = Map.copyOf(cost);
        if (quantity <= 0 || cost.isEmpty() || cost.values().stream().anyMatch(asked -> asked <= 0)) {
            throw new IllegalArgumentException("A barter gives and asks for something: " + quantity + " for " + cost);
        }
    }

    /**
     * Nombre de trocs que paie exactement ce qui est posé sur la table ; vide s'il manque quelque chose ou s'il y a
     * quoi que ce soit en trop : le joueur ne donne jamais plus que le prix.
     */
    public OptionalInt timesPaidBy(Map<Integer, Integer> offered) {
        if (!offered.keySet().equals(cost.keySet())) {
            return OptionalInt.empty();
        }
        int first = cost.keySet().iterator().next();
        int times = offered.get(first) / cost.get(first);
        boolean exact = times > 0 && cost.entrySet().stream()
                .allMatch(asked -> offered.get(asked.getKey()) == (long) asked.getValue() * times);
        return exact ? OptionalInt.of(times) : OptionalInt.empty();
    }
}
