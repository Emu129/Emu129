package fr.emu129.network.game;

import java.util.Objects;
import java.util.OptionalInt;

import fr.emu129.application.port.in.achievement.AchievementOverview;
import fr.emu129.application.port.in.achievement.AchievementsUseCase;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.outgoing.ChatResponse;
import fr.emu129.protocol.outgoing.InGameResponse;

/** Les succès du joueur : où il en est, et les récompenses qu'il réclame. */
final class AchievementHandler {

    static final String FIGHTING_NOTICE = "Tu recevras tes récompenses de succès après le combat.";
    static final String EXPERIENCE_LOCKED_NOTICE =
            "Ton expérience est verrouillée : déverrouille-la pour recevoir celle de tes succès.";
    private static final String NOTICE_COLOR = "FF0000";

    private final MessageSink sink;
    private final AchievementsUseCase achievements;
    private final CharacterId characterId;

    AchievementHandler(MessageSink sink, AchievementsUseCase achievements, CharacterId characterId) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.achievements = Objects.requireNonNull(achievements, "achievements");
        this.characterId = Objects.requireNonNull(characterId, "characterId");
    }

    void sendAll() {
        AchievementOverview overview = achievements.overview(characterId);
        sink.send(new InGameResponse.AchievementScore(overview.score()));
        if (!overview.earned().isEmpty() || !overview.started().isEmpty()) {
            sink.send(new InGameResponse.AchievementList(overview.earned().stream()
                    .map(earned -> new InGameResponse.AchievementList.Earned(earned.achievementId(),
                            earned.at().toEpochMilli(), !earned.rewardAvailable()))
                    .toList(), overview.started()));
        }
    }

    void claim(OptionalInt achievementId) {
        switch (achievements.claim(characterId, achievementId)) {
            case FIGHTING -> sink.send(new ChatResponse.ServerNotice(FIGHTING_NOTICE, NOTICE_COLOR));
            case EXPERIENCE_LOCKED ->
                    sink.send(new ChatResponse.ServerNotice(EXPERIENCE_LOCKED_NOTICE, NOTICE_COLOR));
            case CLAIMED, NOTHING -> {
            }
            default -> {
            }
        }
    }
}
