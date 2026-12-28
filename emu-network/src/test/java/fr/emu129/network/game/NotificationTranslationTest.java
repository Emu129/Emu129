package fr.emu129.network.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.GameNotification.AllegianceChanged.Event;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Characteristic;
import fr.emu129.domain.item.Pets;
import fr.emu129.domain.item.SpellBoost;
import fr.emu129.domain.job.CharacterJobs;
import fr.emu129.network.transport.RecordingSink;
import fr.emu129.protocol.outgoing.ChatResponse;
import fr.emu129.protocol.outgoing.InGameResponse;
import fr.emu129.protocol.outgoing.ServerMessage;
import fr.emu129.protocol.outgoing.Tip;

/** Ce que le serveur de jeu envoie au client pour chaque notification simple des cas d'usage. */
class NotificationTranslationTest {

    private static final String NOTICE_COLOR = "888888";

    private final RecordingSink sink = new RecordingSink();
    private int reloads;
    private final SessionPlayerConnection connection = new SessionPlayerConnection(sink, () -> reloads++);

    private static Arguments sends(GameNotification notification, ServerMessage... messages) {
        return Arguments.of(notification.getClass().getSimpleName(), notification,
                Stream.of(messages).map(ServerMessage::encode).toList());
    }

    private static ChatResponse info(String id, String parameters) {
        return new ChatResponse.InfoMessage(id, parameters);
    }

    static Stream<Arguments> notifications() {
        return Stream.of(
                sends(new GameNotification.EmoteLearned(12), new InGameResponse.EmoteLearned(12)),
                sends(new GameNotification.PassagesChanged(List.of(210, 211), true),
                        new InGameResponse.PassagesChanged(List.of(210, 211), true)),
                sends(new GameNotification.GroundItemGone(301), new InGameResponse.GroundItemGone(301)),
                sends(new GameNotification.SpellBoosted(new SpellBoost(283, 161, 15)),
                        new InGameResponse.GearSpellBoost(283, 161, 15)),
                sends(new GameNotification.FavoriteItemKept(), info(InGameHandler.FAVORITE_ITEM_MESSAGE_ID, "")),
                sends(new GameNotification.AchievementAdvanced(546, 12, 3),
                        new InGameResponse.AchievementProgress(546, 12, 3)),
                sends(new GameNotification.AchievementCompleted(546, Instant.ofEpochMilli(1_700_000_000_123L), true, 40),
                        new InGameResponse.AchievementScore(40),
                        new InGameResponse.AchievementCompleted(546, 1_700_000_000_123L),
                        new InGameResponse.AchievementReward(546, false)),
                sends(new GameNotification.AchievementCompleted(547, Instant.ofEpochMilli(5), false, 10),
                        new InGameResponse.AchievementScore(10), new InGameResponse.AchievementCompleted(547, 5)),
                sends(new GameNotification.AchievementRewarded(546), new InGameResponse.AchievementReward(546, true)),
                sends(new GameNotification.LifeRegenerationChanged(1500), new InGameResponse.LifeRegeneration(1500)),
                sends(new GameNotification.SpecializationChanged(21), new InGameResponse.SpecializationChanged(21)),
                sends(new GameNotification.AllegianceChanged(Event.HONOUR_WON, List.of(120, 3)), info("080", "120~3")),
                sends(new GameNotification.ExperienceGained(125_000L),
                        info(SessionPlayerConnection.EXPERIENCE_GAINED, "125000")),
                sends(new GameNotification.CharacteristicPointsGained(5),
                        info(SessionPlayerConnection.CHARACTERISTIC_POINTS_GAINED, "5")),
                sends(new GameNotification.SpellPointsGained(2), info(SessionPlayerConnection.SPELL_POINTS_GAINED, "2")),
                sends(new GameNotification.SpellForgettingOpened(), new InGameResponse.SpellForgettingOpened()),
                sends(new GameNotification.ForbiddenOnMap(), info(SessionPlayerConnection.FORBIDDEN_ON_MAP, "")),
                sends(new GameNotification.JobLearned(28), info(SessionPlayerConnection.JOB_LEARNED, "28"),
                        new InGameResponse.TipShown(Tip.RESOURCE_GATHERING)),
                sends(new GameNotification.JobLearningRefused(CharacterJobs.Refusal.ALREADY_KNOWN, 28),
                        info(SessionPlayerConnection.JOB_ALREADY_KNOWN, "")),
                sends(new GameNotification.JobLearningRefused(CharacterJobs.Refusal.OTHER_JOBS_TOO_LOW, 28),
                        info(SessionPlayerConnection.OTHER_JOBS_TOO_LOW,
                                String.valueOf(CharacterJobs.LEVEL_FOR_ANOTHER_JOB))),
                sends(new GameNotification.JobLearningRefused(CharacterJobs.Refusal.BASE_JOB_TOO_LOW, 44),
                        info(SessionPlayerConnection.JOB_NOT_LEARNABLE, "44")),
                sends(new GameNotification.JobLevelReached(28, 30), new InGameResponse.JobLevelReached(28, 30)),
                sends(new GameNotification.JobForgotten(28), new InGameResponse.JobRemoved(28)),
                sends(new GameNotification.CurrentJobChanged(OptionalInt.of(28)),
                        new InGameResponse.CurrentJob(OptionalInt.of(28))),
                sends(new GameNotification.CurrentJobChanged(OptionalInt.empty()),
                        new InGameResponse.CurrentJob(OptionalInt.empty())),
                sends(new GameNotification.HarvestedQuantityShown(new CharacterId(7), 4),
                        new InGameResponse.HarvestedQuantity(7, 4)),
                sends(new GameNotification.ZaapDiscovered(), info("024", "")),
                sends(new GameNotification.Information("Le serveur redémarre."),
                        new ChatResponse.ServerNotice("Le serveur redémarre.", NOTICE_COLOR)),
                sends(new GameNotification.Announcement("Bienvenue"),
                        new ChatResponse.ServerNotice("Bienvenue", "FF00FF")),
                sends(new GameNotification.BarterOpened(-3), new InGameResponse.BarterOpened(-3)),
                sends(new GameNotification.BarterReadinessChanged(-3, true),
                        new InGameResponse.TradeReadinessChanged(-3, true)),
                sends(new GameNotification.WeaponVanished(), info(SessionPlayerConnection.WEAPON_VANISHED, "")),
                sends(new GameNotification.KennelOpened(-4), new InGameResponse.PetTableOpened(-4)),
                sends(new GameNotification.PetResurrectionOpened(-5), new InGameResponse.PetTableOpened(-5)),
                sends(new GameNotification.CraftQuantityChanged(6), new InGameResponse.CraftQuantity(6)),
                sends(new GameNotification.CraftLoopStarted(8), new InGameResponse.CraftLoopStart(8)),
                sends(new GameNotification.FighterPlaced(7, 250), new InGameResponse.FightersPlaced(List.of(
                        new InGameResponse.FightersPlaced.FighterCell(7, 250)))),
                sends(new GameNotification.FighterReadinessChanged(7, true), new InGameResponse.FighterReady(7, true)),
                sends(new GameNotification.TrialShown(3, OptionalLong.of(-2), 546),
                        new InGameResponse.FightTrialShown(3, OptionalLong.of(-2), 546)),
                sends(new GameNotification.ChallengeTargetShown(-2, 180), new InGameResponse.ChallengeTargetShown(-2, 180)),
                sends(new GameNotification.ChallengeResolved(3, true), new InGameResponse.FightChallengeResolved(3, true)),
                sends(new GameNotification.FightFlagRemoved(9), new InGameResponse.FightFlagRemoved(9)),
                sends(new GameNotification.FighterFled(7, "Fuyard"), new InGameResponse.FighterDied(7, 7),
                        new ChatResponse.ServerNotice("Fuyard a abandonné le combat.", NOTICE_COLOR)),
                sends(new GameNotification.PartyInvitationClosed(), new InGameResponse.PartyInvitationClosed()),
                sends(new GameNotification.CompassCleared(), new InGameResponse.CompassPointed(Optional.empty())),
                sends(new GameNotification.ChallengeProposed(7, 8), new InGameResponse.ChallengeProposed(7, 8)),
                sends(new GameNotification.ChallengeAnswered(7, 8, false),
                        new InGameResponse.ChallengeAnswered(7, 8, false)),
                sends(new GameNotification.PlayerAggressed(7, 8), new InGameResponse.PlayerAggressed(7, 8)),
                sends(new GameNotification.FighterDisconnected(7, "Absent", 20),
                        new ChatResponse.InfoMessage("1182", "Absent~20")),
                sends(new GameNotification.FighterStillAway("Absent", 19),
                        new ChatResponse.InfoMessage("0162", "Absent~19")),
                sends(new GameNotification.FighterBack("Absent"), new ChatResponse.InfoMessage("1184", "Absent")),
                sends(new GameNotification.FighterAbandoned(7, "Absent"), new InGameResponse.FighterDied(7, 7),
                        new ChatResponse.ServerNotice("Absent n'est pas revenu à temps.", NOTICE_COLOR)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("notifications")
    void aNotificationBecomesThePacketsOfTheClient(String name, GameNotification notification, List<String> packets) {
        connection.notify(notification);

        assertThat(sink.sent()).containsExactlyElementsOf(packets);
        assertThat(packets).isNotEmpty().doesNotContain("");
    }

    @ParameterizedTest
    @EnumSource(Characteristic.class)
    void eachCharacteristicGainedHasItsOwnMessage(Characteristic characteristic) {
        connection.notify(new GameNotification.CharacteristicGained(characteristic, 3));

        assertThat(sink.sent()).containsExactly(
                new ChatResponse.InfoMessage(SessionPlayerConnection.characteristicGained(characteristic), "3").encode());
    }

    @Test
    void theMessagesOfCharacteristicsAllegianceAndPetsAreThoseOfTheClient() {
        assertThat(Stream.of(Characteristic.values()).map(SessionPlayerConnection::characteristicGained))
                .doesNotHaveDuplicates().contains("09", "010", "011", "012", "013", "014");

        for (Event event : Event.values()) {
            connection.notify(new GameNotification.AllegianceChanged(event, List.of(1)));
        }
        for (Pets.Reaction reaction : Pets.Reaction.values()) {
            connection.notify(new GameNotification.PetReacted(reaction));
        }
        assertThat(sink.sent()).doesNotHaveDuplicates()
                .hasSize(Event.values().length + Pets.Reaction.values().length)
                .contains(new ChatResponse.InfoMessage("082", "1").encode(),
                        new ChatResponse.InfoMessage("043", "1").encode(),
                        new ChatResponse.InfoMessage("025", "").encode(),
                        new ChatResponse.InfoMessage("154", "").encode());
    }

    @Test
    void aReloadedCharacterAsksTheSessionToReloadItAndSendsNothing() {
        connection.notify(new GameNotification.CharacterReloaded());

        assertThat(reloads).isEqualTo(1);
        assertThat(sink.sent()).isEmpty();
    }
}
