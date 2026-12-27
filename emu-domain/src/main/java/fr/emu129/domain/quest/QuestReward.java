package fr.emu129.domain.quest;

import java.util.Comparator;
import java.util.List;

/**
 * Récompense d'une étape, donnée quand tous ses objectifs sont remplis. Le client l'affiche d'après son fichier
 * lang (Q.s) : les deux doivent concorder.
 *
 * @param items   objets donnés
 * @param spells  sorts appris (au niveau 1)
 * @param byLevel expérience et kamas qui s'y ajoutent selon le niveau du joueur
 */
public record QuestReward(long experience, long kamas, List<Item> items, List<Integer> spells, List<ByLevel> byLevel) {

    public static final QuestReward NONE = new QuestReward(0, 0, List.of(), List.of());

    public QuestReward {
        if (experience < 0 || kamas < 0) {
            throw new IllegalArgumentException("Negative reward: " + experience + " xp, " + kamas + " kamas");
        }
        items = List.copyOf(items);
        spells = List.copyOf(spells);
        byLevel = List.copyOf(byLevel);
    }

    /** Récompense qui ne dépend pas du niveau. */
    public QuestReward(long experience, long kamas, List<Item> items, List<Integer> spells) {
        this(experience, kamas, items, spells, List.of());
    }

    /** Ce que reçoit un joueur de ce niveau. */
    public QuestReward at(int level) {
        return byLevel.stream()
                .filter(share -> share.minLevel() <= level)
                .max(Comparator.comparingInt(ByLevel::minLevel))
                .map(share -> new QuestReward(experience + share.experience(), kamas + share.kamas(), items, spells))
                .orElse(this);
    }

    public boolean isEmpty() {
        return experience == 0 && kamas == 0 && items.isEmpty() && spells.isEmpty() && byLevel.isEmpty();
    }

    /** Part de la récompense des joueurs de ce niveau et au-delà, jusqu'à la part suivante. */
    public record ByLevel(int minLevel, long experience, long kamas) {

        public ByLevel {
            if (minLevel < 0 || experience < 0 || kamas < 0) {
                throw new IllegalArgumentException("Invalid reward from level " + minLevel);
            }
        }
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
