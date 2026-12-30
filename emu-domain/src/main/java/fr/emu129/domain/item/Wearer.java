package fr.emu129.domain.item;

import java.util.Map;
import java.util.Objects;
import java.util.Set;

import fr.emu129.domain.alignment.Allegiance;
import fr.emu129.domain.alignment.AllegianceView;
import fr.emu129.domain.character.Characteristics;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Stats;

/**
 * Le personnage qui porte les objets, vu par son inventaire : de quoi vérifier le niveau et les conditions
 * d'un objet. Les bonus de l'équipement viennent de l'inventaire lui-même.
 *
 * @param baseStats       caractéristiques de base, sans équipement (PA, PM, points investis…)
 * @param ongoingQuestIds quêtes en cours, que regardent certaines conditions (Qa)
 * @param fulfilledObjectiveIds objectifs déjà remplis de leur étape en cours (Qo)
 * @param finishedQuestIds quêtes terminées (Qf)
 * @param knownSpellIds   sorts connus (SK)
 * @param allegiance      son camp, que regardent les conditions Ps, Pa, PP et Pg
 * @param civilStatus     ses métiers, son mariage et son rang (PJ, Pj, PR, PX)
 */
public record Wearer(Level level, int breedId, int genderId, long kamas, String name, Stats baseStats,
                     Set<Integer> ongoingQuestIds, Set<Integer> fulfilledObjectiveIds, Set<Integer> finishedQuestIds,
                     Set<Integer> knownSpellIds, AllegianceView allegiance, CivilStatus civilStatus) {

    public Wearer {
        Objects.requireNonNull(level, "level");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(baseStats, "baseStats");
        Objects.requireNonNull(allegiance, "allegiance");
        Objects.requireNonNull(civilStatus, "civilStatus");
        ongoingQuestIds = Set.copyOf(ongoingQuestIds);
        fulfilledObjectiveIds = Set.copyOf(fulfilledObjectiveIds);
        finishedQuestIds = Set.copyOf(finishedQuestIds);
        knownSpellIds = Set.copyOf(knownSpellIds);
    }

    /** Personnage neutre, sans quête en cours. */
    public Wearer(Level level, int breedId, int genderId, long kamas, String name, Stats baseStats) {
        this(level, breedId, genderId, kamas, name, baseStats, Set.of(), Set.of(), Set.of(), Set.of(),
                AllegianceView.of(Allegiance.NEUTRAL), CivilStatus.NONE);
    }

    /** Le même personnage, avec ces quêtes en cours, dont voici les objectifs déjà remplis, et ces quêtes terminées. */
    public Wearer withQuests(Set<Integer> ongoing, Set<Integer> objectiveIds, Set<Integer> finished) {
        return new Wearer(level, breedId, genderId, kamas, name, baseStats, ongoing, objectiveIds, finished,
                knownSpellIds, allegiance, civilStatus);
    }

    /** Le même personnage, qui connaît ces sorts. */
    public Wearer withSpells(Set<Integer> spellIds) {
        return new Wearer(level, breedId, genderId, kamas, name, baseStats, ongoingQuestIds, fulfilledObjectiveIds,
                finishedQuestIds, spellIds, allegiance, civilStatus);
    }

    /** Le même personnage, dans ce camp. */
    public Wearer withAllegiance(AllegianceView view) {
        return new Wearer(level, breedId, genderId, kamas, name, baseStats, ongoingQuestIds,
                fulfilledObjectiveIds, finishedQuestIds, knownSpellIds, view, civilStatus);
    }

    /** Le même personnage, avec ces métiers, ce mariage et ce rang. */
    public Wearer withCivilStatus(CivilStatus status) {
        return new Wearer(level, breedId, genderId, kamas, name, baseStats, ongoingQuestIds,
                fulfilledObjectiveIds, finishedQuestIds, knownSpellIds, allegiance, status);
    }

    /** Le personnage tel que son inventaire le voit pour vérifier le niveau et les conditions des objets. */
    public static Wearer of(PlayerCharacter character) {
        return new Wearer(character.level(), character.breed().id(), character.gender().id(),
                character.kamas().amount(), character.name().value(), Characteristics.of(character).base())
                .withAllegiance(AllegianceView.of(character.allegiance()));
    }

    /** Personnage dont on ne connaît que le niveau : aucune classe, aucun sexe, aucune caractéristique. */
    public static Wearer atLevel(Level level) {
        return new Wearer(level, 0, -1, 0, "", Stats.NONE);
    }

    /**
     * Tel que les conditions le regardent.
     *
     * @param equipment        bonus de l'équipement
     * @param ownedItems       objets portés ou dans le sac, et combien de chacun
     * @param souls            nombre d'âmes de chaque espèce dans ses pierres
     * @param fullVessels      fragments de Dofus pleins d'âmes
     */
    public ConditionSubject with(Stats equipment, Map<Integer, Integer> ownedItems, Map<Integer, Integer> souls,
                                 Set<Integer> fullVessels) {
        return new ConditionSubject(level.value(), breedId, genderId, kamas, name, baseStats,
                baseStats.plus(equipment), ownedItems, ongoingQuestIds, fulfilledObjectiveIds,
                finishedQuestIds, knownSpellIds, souls, fullVessels, allegiance, civilStatus);
    }
}
