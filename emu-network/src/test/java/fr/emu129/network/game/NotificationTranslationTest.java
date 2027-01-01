package fr.emu129.network.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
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

import fr.emu129.application.port.out.AllegianceNotification.AllegianceChanged.Event;
import fr.emu129.application.port.out.AllegianceNotification;
import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.ExchangeNotification;
import fr.emu129.application.port.out.FightFlagNotification;
import fr.emu129.application.port.out.FightNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.ItemNotification;
import fr.emu129.application.port.out.JobNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.PartyNotification;
import fr.emu129.application.port.out.QuestNotification;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Characteristic;
import fr.emu129.domain.chat.ChatText;
import fr.emu129.domain.item.Pets;
import fr.emu129.domain.item.SpellBoost;
import fr.emu129.domain.job.CharacterJobs;
import fr.emu129.network.transport.RecordingSink;
import fr.emu129.protocol.outgoing.CharacterResponse;
import fr.emu129.protocol.outgoing.ChatResponse;
import fr.emu129.protocol.outgoing.ExchangeResponse;
import fr.emu129.protocol.outgoing.FightFlagResponse;
import fr.emu129.protocol.outgoing.FightResponse;
import fr.emu129.protocol.outgoing.JobResponse;
import fr.emu129.protocol.outgoing.MapResponse;
import fr.emu129.protocol.outgoing.PartyResponse;
import fr.emu129.protocol.outgoing.QuestResponse;
import fr.emu129.protocol.outgoing.ServerMessage;
import fr.emu129.protocol.outgoing.SocialResponse;
import fr.emu129.protocol.outgoing.Tip;

/** Ce que le serveur de jeu envoie au client pour chaque notification simple des cas d'usage. */
class NotificationTranslationTest {

    private static final String NOTICE_COLOR = "888888";

    private final RecordingSink sink = new RecordingSink();
    private int reloads;
    private final SessionPlayerConnection connection = new SessionPlayerConnection(sink, () -> reloads++, Clock.systemUTC());

    private static Arguments sends(GameNotification notification, ServerMessage... messages) {
        return Arguments.of(notification.getClass().getSimpleName(), notification,
                Stream.of(messages).map(ServerMessage::encode).toList());
    }

    private static ChatResponse info(String id, String parameters) {
        return new ChatResponse.InfoMessage(id, parameters);
    }

    static Stream<Arguments> notifications() {
        return Stream.of(
                sends(new ChatNotification.EmoteLearned(12), new SocialResponse.EmoteLearned(12)),
                sends(new MapNotification.PassagesChanged(List.of(210, 211), true),
                        new MapResponse.PassagesChanged(List.of(210, 211), true)),
                sends(new MapNotification.GroundItemGone(301), new MapResponse.GroundItemGone(301)),
                sends(new ItemNotification.SpellBoosted(new SpellBoost(283, 161, 15)),
                        new CharacterResponse.GearSpellBoost(283, 161, 15)),
                sends(new ItemNotification.FavoriteItemKept(), info(InventoryHandler.FAVORITE_ITEM_MESSAGE_ID, "")),
                sends(new QuestNotification.AchievementAdvanced(546, 12, 3),
                        new QuestResponse.AchievementProgress(546, 12, 3)),
                sends(new QuestNotification.AchievementCompleted(546, Instant.ofEpochMilli(1_700_000_000_123L), true, 40),
                        new QuestResponse.AchievementScore(40),
                        new QuestResponse.AchievementCompleted(546, 1_700_000_000_123L),
                        new QuestResponse.AchievementReward(546, false)),
                sends(new QuestNotification.AchievementCompleted(547, Instant.ofEpochMilli(5), false, 10),
                        new QuestResponse.AchievementScore(10), new QuestResponse.AchievementCompleted(547, 5)),
                sends(new QuestNotification.AchievementRewarded(546), new QuestResponse.AchievementReward(546, true)),
                sends(new CharacterNotification.LifeRegenerationChanged(1500), new CharacterResponse.LifeRegeneration(1500)),
                sends(new AllegianceNotification.SpecializationChanged(21), new CharacterResponse.SpecializationChanged(21)),
                sends(new AllegianceNotification.AllegianceChanged(Event.HONOUR_WON, List.of(120, 3)), info("080", "120~3")),
                sends(new CharacterNotification.ExperienceGained(125_000L),
                        info(CharacterNotificationTranslator.EXPERIENCE_GAINED, "125000")),
                sends(new CharacterNotification.CharacteristicPointsGained(5),
                        info(CharacterNotificationTranslator.CHARACTERISTIC_POINTS_GAINED, "5")),
                sends(new CharacterNotification.SpellPointsGained(2),
                        info(CharacterNotificationTranslator.SPELL_POINTS_GAINED, "2")),
                sends(new CharacterNotification.SpellForgettingOpened(), new CharacterResponse.SpellForgettingOpened()),
                sends(new MapNotification.ForbiddenOnMap(), info(MapNotificationTranslator.FORBIDDEN_ON_MAP, "")),
                sends(new JobNotification.JobLearned(28), info(JobNotificationTranslator.JOB_LEARNED, "28"),
                        new MapResponse.TipShown(Tip.RESOURCE_GATHERING)),
                sends(new JobNotification.JobLearningRefused(CharacterJobs.Refusal.ALREADY_KNOWN, 28),
                        info(JobNotificationTranslator.JOB_ALREADY_KNOWN, "")),
                sends(new JobNotification.JobLearningRefused(CharacterJobs.Refusal.OTHER_JOBS_TOO_LOW, 28),
                        info(JobNotificationTranslator.OTHER_JOBS_TOO_LOW,
                                String.valueOf(CharacterJobs.LEVEL_FOR_ANOTHER_JOB))),
                sends(new JobNotification.JobLearningRefused(CharacterJobs.Refusal.BASE_JOB_TOO_LOW, 44),
                        info(JobNotificationTranslator.JOB_NOT_LEARNABLE, "44")),
                sends(new JobNotification.JobLevelReached(28, 30), new JobResponse.JobLevelReached(28, 30)),
                sends(new JobNotification.JobForgotten(28), new JobResponse.JobRemoved(28)),
                sends(new JobNotification.CurrentJobChanged(OptionalInt.of(28)),
                        new JobResponse.CurrentJob(OptionalInt.of(28))),
                sends(new JobNotification.CurrentJobChanged(OptionalInt.empty()),
                        new JobResponse.CurrentJob(OptionalInt.empty())),
                sends(new JobNotification.HarvestedQuantityShown(new CharacterId(7), 4),
                        new MapResponse.HarvestedQuantity(7, 4)),
                sends(new MapNotification.ZaapDiscovered(), info("024", "")),
                sends(new ChatNotification.Information("Le serveur redémarre."),
                        new ChatResponse.ServerNotice("Le serveur redémarre.", NOTICE_COLOR)),
                sends(new ChatNotification.Announcement("Bienvenue"),
                        new ChatResponse.ServerNotice("Bienvenue", "C10000")),
                sends(new ChatNotification.ModeratorMessage("Gardien", new ChatText("Stop ; reviens~ici|vite &lt;3 &gt;")),
                        info("116", "[Modération] <b><a href='asfunction:onHref,ShowPlayerPopupMenu,Gardien'>Gardien"
                                + "</a></b>~Stop , reviens-ici/vite ‹3 ›")),
                sends(new ChatNotification.ModeratorMessageSent("Joueur", new ChatText("Stop ; reviens")),
                        info("116", "[Modération] à <b><a href='asfunction:onHref,ShowPlayerPopupMenu,Joueur'>Joueur"
                                + "</a></b>~Stop , reviens")),
                sends(new ChatNotification.Kicked("Gardien", ""),
                        new ChatResponse.ClosingMessage(18, List.of("Gardien", ""))),
                sends(new ChatNotification.Kicked("Gardien", "Insultes"),
                        new ChatResponse.ClosingMessage(18, List.of("Gardien", "\nInsultes"))),
                sends(new ExchangeNotification.BarterOpened(-3), new ExchangeResponse.BarterOpened(-3)),
                sends(new ExchangeNotification.BarterReadinessChanged(-3, true),
                        new ExchangeResponse.TradeReadinessChanged(-3, true)),
                sends(new ItemNotification.WeaponVanished(), info(ItemNotificationTranslator.WEAPON_VANISHED, "")),
                sends(new ItemNotification.KennelOpened(-4), new ExchangeResponse.PetTableOpened(-4)),
                sends(new ItemNotification.PetResurrectionOpened(-5), new ExchangeResponse.PetTableOpened(-5)),
                sends(new JobNotification.CraftQuantityChanged(6), new JobResponse.CraftQuantity(6)),
                sends(new JobNotification.CraftLoopStarted(8), new JobResponse.CraftLoopStart(8)),
                sends(new FightNotification.FighterPlaced(7, 250), new FightResponse.FightersPlaced(List.of(
                        new FightResponse.FightersPlaced.FighterCell(7, 250)))),
                sends(new FightNotification.FighterReadinessChanged(7, true), new FightResponse.FighterReady(7, true)),
                sends(new FightNotification.TrialShown(3, OptionalLong.of(-2), 546),
                        new FightResponse.FightTrialShown(3, OptionalLong.of(-2), 546)),
                sends(new FightNotification.ChallengeTargetShown(-2, 180), new FightResponse.ChallengeTargetShown(-2, 180)),
                sends(new FightNotification.ChallengeResolved(3, true), new FightResponse.FightChallengeResolved(3, true)),
                sends(new FightFlagNotification.FightFlagRemoved(9), new FightFlagResponse.FightFlagRemoved(9)),
                sends(new FightNotification.FighterFled(7, "Fuyard"), new FightResponse.FighterDied(7, 7),
                        new ChatResponse.ServerNotice("Fuyard a abandonné le combat.", NOTICE_COLOR)),
                sends(new PartyNotification.PartyInvitationClosed(), new PartyResponse.PartyInvitationClosed()),
                sends(new PartyNotification.CompassCleared(), new MapResponse.CompassPointed(Optional.empty())),
                sends(new FightFlagNotification.ChallengeProposed(7, 8), new FightFlagResponse.ChallengeProposed(7, 8)),
                sends(new FightFlagNotification.ChallengeAnswered(7, 8, false),
                        new FightFlagResponse.ChallengeAnswered(7, 8, false)),
                sends(new FightFlagNotification.PlayerAggressed(7, 8), new FightFlagResponse.PlayerAggressed(7, 8)),
                sends(new FightNotification.FighterDisconnected(7, "Absent", 20),
                        new ChatResponse.InfoMessage("1182", "Absent~20")),
                sends(new FightNotification.FighterStillAway("Absent", 19),
                        new ChatResponse.InfoMessage("0162", "Absent~19")),
                sends(new FightNotification.FighterBack("Absent"), new ChatResponse.InfoMessage("1184", "Absent")),
                sends(new FightNotification.FighterAbandoned(7, "Absent"), new FightResponse.FighterDied(7, 7),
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
        connection.notify(new CharacterNotification.CharacteristicGained(characteristic, 3));

        assertThat(sink.sent()).containsExactly(
                new ChatResponse.InfoMessage(CharacterNotificationTranslator.characteristicGained(characteristic), "3").encode());
    }

    @Test
    void theMessagesOfCharacteristicsAllegianceAndPetsAreThoseOfTheClient() {
        assertThat(Stream.of(Characteristic.values()).map(CharacterNotificationTranslator::characteristicGained))
                .doesNotHaveDuplicates().contains("09", "010", "011", "012", "013", "014");

        for (Event event : Event.values()) {
            connection.notify(new AllegianceNotification.AllegianceChanged(event, List.of(1)));
        }
        for (Pets.Reaction reaction : Pets.Reaction.values()) {
            connection.notify(new ItemNotification.PetReacted(reaction));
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
        connection.notify(new MapNotification.CharacterReloaded());

        assertThat(reloads).isEqualTo(1);
        assertThat(sink.sent()).isEmpty();
    }
}
