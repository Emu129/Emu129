package fr.emu129.domain.quest;

import java.util.List;

/**
 * Récompense d'une étape, donnée quand tous ses objectifs sont remplis. Le client l'affiche d'après son fichier
 * lang (Q.s) : les deux doivent concorder.
 *
 * @param items  objets donnés
 * @param spells sorts appris (au niveau 1)
 */
public record QuestReward(long experience, long kamas, List<Item> items, List<Integer> spells) {

    public static final QuestReward NONE = new QuestReward(0, 0, List.of(), List.of());

    public QuestReward {
        if (experience < 0 || kamas < 0) {
            throw new IllegalArgumentException("Negative reward: " + experience + " xp, " + kamas + " kamas");
        }
        items = List.copyOf(items);
        spells = List.copyOf(spells);
    }

    public boolean isEmpty() {
        return experience == 0 && kamas == 0 && items.isEmpty() && spells.isEmpty();
    }

    /** Objets donnés en récompense. */
    public record Item(int templateId, int quantity) {

        public Item {
            if (quantity <= 0) {
                throw new IllegalArgumentException("Quantity must be positive: " + quantity);
            }
        }
    }
}
