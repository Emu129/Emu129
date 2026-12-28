package fr.emu129.application.port.out;

import java.time.Instant;
import java.util.Objects;

/** L'avancée des quêtes et des succès. */
public sealed interface QuestNotification extends GameNotification {

    /** « Nouvelle quête : %1 ». */
    record QuestStarted(int questId) implements QuestNotification {
    }

    /** « Quête mise à jour : %1 » : un objectif rempli, ou une étape franchie. */
    record QuestUpdated(int questId) implements QuestNotification {
    }

    /** Un objectif de succès avance. */
    record AchievementAdvanced(int achievementId, int objectiveId, int progress) implements QuestNotification {
    }

    /**
     * Un succès vient d'être obtenu.
     *
     * @param score total de ses points de succès
     */
    record AchievementCompleted(int achievementId, Instant at, boolean rewardAvailable, int score)
            implements QuestNotification {
        public AchievementCompleted {
            Objects.requireNonNull(at, "at");
        }
    }

    /** La récompense d'un succès a été reçue. */
    record AchievementRewarded(int achievementId) implements QuestNotification {
    }

    /** « Quête terminée : %1 ». */
    record QuestFinished(int questId) implements QuestNotification {
    }
}
