package fr.emu129.domain.item;

import java.util.Objects;
import java.util.Set;

/**
 * Ce que les conditions d'un objet regardent chez un personnage.
 *
 * @param baseStats        caractéristiques de base (sans équipement)
 * @param totalStats       caractéristiques avec l'équipement retenu
 * @param ownedTemplateIds modèles des objets possédés, portés ou dans le sac
 */
public record ConditionSubject(int level, int breedId, int genderId, long kamas, String name, Stats baseStats,
                               Stats totalStats, Set<Integer> ownedTemplateIds) {

    public ConditionSubject {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(baseStats, "baseStats");
        Objects.requireNonNull(totalStats, "totalStats");
        ownedTemplateIds = Set.copyOf(ownedTemplateIds);
    }
}
