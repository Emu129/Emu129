package fr.emu129.domain.quest;

import java.time.Instant;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Où en est un personnage dans une quête : l'étape en cours et ses objectifs déjà remplis. Une quête terminée
 * garde sa dernière étape et n'a plus d'objectif en cours.
 *
 * @param finishedAt moment où il l'a terminée ; vide si elle est en cours, ou si ce moment n'a pas été retenu
 */
public record QuestProgress(int questId, int stepId, Set<Integer> completedObjectives, boolean finished,
                            Optional<Instant> finishedAt) {

    public QuestProgress {
        completedObjectives = Set.copyOf(completedObjectives);
        Objects.requireNonNull(finishedAt, "finishedAt");
    }

    public QuestProgress(int questId, int stepId, Set<Integer> completedObjectives, boolean finished) {
        this(questId, stepId, completedObjectives, finished, Optional.empty());
    }

    /** La quête commence à sa première étape, sans objectif rempli. */
    public static QuestProgress start(Quest quest) {
        return new QuestProgress(quest.id(), quest.firstStep().id(), Set.of(), false);
    }

    /** La même, terminée à ce moment. */
    public QuestProgress finishedOn(Instant moment) {
        return new QuestProgress(questId, stepId, completedObjectives, true, Optional.of(moment));
    }

    public boolean ongoing() {
        return !finished;
    }

    /** Le joueur a fait un autre choix : la quête reprend au début de cette étape. */
    public QuestProgress movedTo(int newStepId) {
        return new QuestProgress(questId, newStepId, Set.of(), false);
    }

    /** Objectifs de l'étape en cours qui restent à remplir ; aucun une fois la quête terminée. */
    public List<QuestObjective> pendingObjectives(Quest quest) {
        if (finished) {
            return List.of();
        }
        return quest.step(stepId).map(step -> step.objectives().stream()
                        .filter(objective -> !completedObjectives.contains(objective.id()))
                        .toList())
                .orElse(List.of());
    }

    /**
     * Un objectif se remplit s'il appartient à l'étape en cours et ne l'est pas déjà. « Retourner voir » attend
     * que les autres objectifs de l'étape soient remplis.
     */
    public boolean canComplete(Quest quest, int objectiveId) {
        List<QuestObjective> pending = pendingObjectives(quest);
        return pending.stream().anyMatch(objective -> objective.id() == objectiveId
                && (objective.type() != ObjectiveType.RETURN_TO_NPC
                || pending.stream().allMatch(other -> other.id() == objectiveId
                || other.type() == ObjectiveType.RETURN_TO_NPC)));
    }

    /**
     * Remplit ces objectifs (ceux qui peuvent l'être, les « retourner voir » en dernier) ; l'étape remplie passe à
     * la suivante, ou termine la quête après la dernière.
     *
     * @return vide si aucun objectif n'a pu être rempli
     */
    public Optional<Advance> complete(Quest quest, Collection<Integer> objectiveIds) {
        Set<Integer> completed = new HashSet<>(completedObjectives);
        QuestProgress current = this;
        boolean changed = false;
        List<QuestObjective> ordered = pendingObjectives(quest).stream()
                .filter(objective -> objectiveIds.contains(objective.id()))
                .sorted((left, right) -> Boolean.compare(left.type() == ObjectiveType.RETURN_TO_NPC,
                        right.type() == ObjectiveType.RETURN_TO_NPC))
                .toList();
        for (QuestObjective objective : ordered) {
            if (current.canComplete(quest, objective.id())) {
                completed.add(objective.id());
                current = new QuestProgress(questId, stepId, completed, false);
                changed = true;
            }
        }
        if (!changed) {
            return Optional.empty();
        }
        if (!current.pendingObjectives(quest).isEmpty()) {
            return Optional.of(new Advance(current, Optional.empty()));
        }
        QuestStep done = quest.step(stepId).orElseThrow();
        QuestProgress after = quest.stepAfter(stepId)
                .map(next -> new QuestProgress(questId, next.id(), Set.of(), false))
                .orElseGet(() -> new QuestProgress(questId, stepId, Set.of(), true));
        return Optional.of(new Advance(after, Optional.of(done)));
    }

    /**
     * Ce qu'ont changé des objectifs remplis.
     *
     * @param finishedStep l'étape remplie, dont il faut donner la récompense
     */
    public record Advance(QuestProgress progress, Optional<QuestStep> finishedStep) {

        public boolean questFinished() {
            return progress.finished();
        }
    }
}
