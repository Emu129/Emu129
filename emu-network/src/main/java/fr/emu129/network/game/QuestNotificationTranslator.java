package fr.emu129.network.game;

import java.util.Objects;

import fr.emu129.application.port.out.QuestNotification;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.outgoing.ChatResponse;
import fr.emu129.protocol.outgoing.QuestResponse;

/** Traduit pour le client : l'avancée des quêtes et des succès. */
final class QuestNotificationTranslator {

    /** « Nouvelle quête : %1 » */
    static final String QUEST_STARTED = "054";
    /** « Quête mise à jour : %1 » */
    static final String QUEST_UPDATED = "055";
    /** « Quête terminée : %1 » */
    static final String QUEST_FINISHED = "056";

    private final MessageSink sink;

    QuestNotificationTranslator(MessageSink sink) {
        this.sink = Objects.requireNonNull(sink, "sink");
    }

    void translate(QuestNotification notification) {
        switch (notification) {
            case QuestNotification.AchievementAdvanced advanced -> sink.send(new QuestResponse.AchievementProgress(
                    advanced.achievementId(), advanced.objectiveId(), advanced.progress()));
            case QuestNotification.AchievementCompleted completed -> {
                sink.send(new QuestResponse.AchievementScore(completed.score()));
                sink.send(new QuestResponse.AchievementCompleted(completed.achievementId(),
                        completed.at().toEpochMilli()));
                if (completed.rewardAvailable()) {
                    sink.send(new QuestResponse.AchievementReward(completed.achievementId(), false));
                }
            }
            case QuestNotification.AchievementRewarded rewarded ->
                    sink.send(new QuestResponse.AchievementReward(rewarded.achievementId(), true));
            case QuestNotification.QuestStarted started ->
                    sink.send(new ChatResponse.InfoMessage(QUEST_STARTED, String.valueOf(started.questId())));
            case QuestNotification.QuestUpdated updated ->
                    sink.send(new ChatResponse.InfoMessage(QUEST_UPDATED, String.valueOf(updated.questId())));
            case QuestNotification.QuestFinished finished ->
                    sink.send(new ChatResponse.InfoMessage(QUEST_FINISHED, String.valueOf(finished.questId())));
        }
    }
}
