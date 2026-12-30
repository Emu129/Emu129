package fr.emu129.domain.item;

import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import fr.emu129.domain.alignment.Allegiance;
import fr.emu129.domain.alignment.AllegianceView;
import fr.emu129.domain.character.Stats;

/**
 * Ce que les conditions d'un objet regardent chez un personnage.
 *
 * @param baseStats        caractéristiques de base (sans équipement)
 * @param totalStats       caractéristiques avec l'équipement retenu
 * @param ownedItems       modèles des objets possédés, portés ou dans le sac
 * @param ongoingQuestIds  quêtes en cours (commencées, pas terminées)
 * @param fulfilledObjectiveIds objectifs déjà remplis de l'étape en cours de ces quêtes
 * @param finishedQuestIds quêtes terminées
 * @param knownSpellIds    sorts connus
 * @param carriedSouls     nombre d'âmes de chaque espèce dans ses pierres
 * @param fullVesselIds    fragments de Dofus (et bouclier) pleins d'âmes
 * @param allegiance       son camp
 * @param civilStatus      ses métiers, son mariage et son rang
 */
public record ConditionSubject(int level, int breedId, int genderId, long kamas, String name, Stats baseStats,
                               Stats totalStats, Map<Integer, Integer> ownedItems, Set<Integer> ongoingQuestIds,
                               Set<Integer> fulfilledObjectiveIds, Set<Integer> finishedQuestIds,
                               Set<Integer> knownSpellIds, Map<Integer, Integer> carriedSouls, Set<Integer> fullVesselIds,
                               AllegianceView allegiance, CivilStatus civilStatus) {

    /** Sans métier ni conjoint. */
    public ConditionSubject(int level, int breedId, int genderId, long kamas, String name, Stats baseStats,
                            Stats totalStats, Set<Integer> ownedTemplateIds, Set<Integer> ongoingQuestIds,
                            Set<Integer> fulfilledObjectiveIds, Set<Integer> finishedQuestIds,
                            Set<Integer> knownSpellIds, Map<Integer, Integer> carriedSouls,
                            AllegianceView allegiance) {
        this(level, breedId, genderId, kamas, name, baseStats, totalStats, oneOfEach(ownedTemplateIds), ongoingQuestIds,
                fulfilledObjectiveIds, finishedQuestIds, knownSpellIds, carriedSouls, Set.of(), allegiance, CivilStatus.NONE);
    }

    /** Personnage neutre. */
    public ConditionSubject(int level, int breedId, int genderId, long kamas, String name, Stats baseStats,
                            Stats totalStats, Set<Integer> ownedTemplateIds, Set<Integer> ongoingQuestIds) {
        this(level, breedId, genderId, kamas, name, baseStats, totalStats, ownedTemplateIds, ongoingQuestIds,
                Set.of(), Set.of(), Set.of(), Map.of(), AllegianceView.of(Allegiance.NEUTRAL));
    }

    /** Personnage neutre, sans quête en cours. */
    public ConditionSubject(int level, int breedId, int genderId, long kamas, String name, Stats baseStats,
                            Stats totalStats, Set<Integer> ownedTemplateIds) {
        this(level, breedId, genderId, kamas, name, baseStats, totalStats, ownedTemplateIds, Set.of());
    }

    public ConditionSubject {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(baseStats, "baseStats");
        Objects.requireNonNull(totalStats, "totalStats");
        Objects.requireNonNull(allegiance, "allegiance");
        Objects.requireNonNull(civilStatus, "civilStatus");
        ownedItems = Map.copyOf(ownedItems);
        ongoingQuestIds = Set.copyOf(ongoingQuestIds);
        fulfilledObjectiveIds = Set.copyOf(fulfilledObjectiveIds);
        finishedQuestIds = Set.copyOf(finishedQuestIds);
        knownSpellIds = Set.copyOf(knownSpellIds);
        carriedSouls = Map.copyOf(carriedSouls);
        fullVesselIds = Set.copyOf(fullVesselIds);
    }

    private static Map<Integer, Integer> oneOfEach(Set<Integer> templateIds) {
        return templateIds.stream().collect(Collectors.toMap(id -> id, id -> 1));
    }
}
