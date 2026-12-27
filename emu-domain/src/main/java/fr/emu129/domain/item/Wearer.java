package fr.emu129.domain.item;

import java.util.Objects;
import java.util.Set;

import fr.emu129.domain.alignment.Allegiance;
import fr.emu129.domain.alignment.AllegianceView;
import fr.emu129.domain.character.Level;

/**
 * Le personnage qui porte les objets, vu par son inventaire : de quoi vérifier le niveau et les conditions
 * d'un objet. Les bonus de l'équipement viennent de l'inventaire lui-même.
 *
 * @param baseStats       caractéristiques de base, sans équipement (PA, PM, points investis…)
 * @param ongoingQuestIds quêtes en cours, que regardent certaines conditions (Qa)
 * @param fulfilledObjectiveIds objectifs déjà remplis de leur étape en cours (Qo)
 * @param allegiance      son camp, que regardent les conditions Ps, Pa, PP et Pg
 */
public record Wearer(Level level, int breedId, int genderId, long kamas, String name, Stats baseStats,
                     Set<Integer> ongoingQuestIds, Set<Integer> fulfilledObjectiveIds, AllegianceView allegiance) {

    public Wearer {
        Objects.requireNonNull(level, "level");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(baseStats, "baseStats");
        Objects.requireNonNull(allegiance, "allegiance");
        ongoingQuestIds = Set.copyOf(ongoingQuestIds);
        fulfilledObjectiveIds = Set.copyOf(fulfilledObjectiveIds);
    }

    /** Personnage neutre, sans quête en cours. */
    public Wearer(Level level, int breedId, int genderId, long kamas, String name, Stats baseStats) {
        this(level, breedId, genderId, kamas, name, baseStats, Set.of(), Set.of(),
                AllegianceView.of(Allegiance.NEUTRAL));
    }

    /** Le même personnage, avec ces quêtes en cours, dont voici les objectifs déjà remplis. */
    public Wearer withOngoingQuests(Set<Integer> questIds, Set<Integer> objectiveIds) {
        return new Wearer(level, breedId, genderId, kamas, name, baseStats, questIds, objectiveIds, allegiance);
    }

    /** Le même personnage, dans ce camp. */
    public Wearer withAllegiance(AllegianceView view) {
        return new Wearer(level, breedId, genderId, kamas, name, baseStats, ongoingQuestIds,
                fulfilledObjectiveIds, view);
    }

    /** Personnage dont on ne connaît que le niveau : aucune classe, aucun sexe, aucune caractéristique. */
    public static Wearer atLevel(Level level) {
        return new Wearer(level, 0, -1, 0, "", Stats.NONE);
    }

    /**
     * Tel que les conditions le regardent.
     *
     * @param equipment        bonus de l'équipement
     * @param ownedTemplateIds objets portés ou dans le sac
     */
    public ConditionSubject with(Stats equipment, Set<Integer> ownedTemplateIds) {
        return new ConditionSubject(level.value(), breedId, genderId, kamas, name, baseStats,
                baseStats.plus(equipment), ownedTemplateIds, ongoingQuestIds, fulfilledObjectiveIds,
                allegiance);
    }
}
