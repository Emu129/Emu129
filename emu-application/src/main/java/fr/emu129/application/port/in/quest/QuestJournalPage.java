package fr.emu129.application.port.in.quest;

import java.util.List;

/**
 * L'étape en cours d'une quête, telle que le journal l'affiche.
 *
 * @param objectives    objectifs de l'étape, dans l'ordre, remplis ou non
 * @param previousSteps étapes déjà faites, de la plus récente à la plus ancienne
 * @param nextSteps     étapes qui restent, dans l'ordre
 */
public record QuestJournalPage(int questId, int stepId, List<Objective> objectives, List<Integer> previousSteps,
                               List<Integer> nextSteps) {

    public QuestJournalPage {
        objectives = List.copyOf(objectives);
        previousSteps = List.copyOf(previousSteps);
        nextSteps = List.copyOf(nextSteps);
    }

    /** Un objectif de l'étape. */
    public record Objective(int id, boolean completed) {
    }
}
