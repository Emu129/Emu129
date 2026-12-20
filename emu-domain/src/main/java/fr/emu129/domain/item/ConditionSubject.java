package fr.emu129.domain.item;

import java.util.Objects;
import java.util.Set;

/**
 * Ce que les conditions d'un objet regardent chez un personnage.
 *
 * @param baseStats        caractéristiques de base (sans équipement)
 * @param totalStats       caractéristiques avec l'équipement retenu
 * @param ownedTemplateIds modèles des objets possédés, portés ou dans le sac
 * @param ongoingQuestIds  quêtes en cours (commencées, pas terminées)
 */
public record ConditionSubject(int level, int breedId, int genderId, long kamas, String name, Stats baseStats,
                               Stats totalStats, Set<Integer> ownedTemplateIds, Set<Integer> ongoingQuestIds) {

    /** Personnage sans quête en cours. */
    public ConditionSubject(int level, int breedId, int genderId, long kamas, String name, Stats baseStats,
                            Stats totalStats, Set<Integer> ownedTemplateIds) {
        this(level, breedId, genderId, kamas, name, baseStats, totalStats, ownedTemplateIds, Set.of());
    }

    public ConditionSubject {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(baseStats, "baseStats");
        Objects.requireNonNull(totalStats, "totalStats");
        ownedTemplateIds = Set.copyOf(ownedTemplateIds);
        ongoingQuestIds = Set.copyOf(ongoingQuestIds);
    }
}
