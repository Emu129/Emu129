package fr.emu129.application.service.achievement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedBreeds;
import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryAchievementRepository;
import fr.emu129.application.fake.InMemoryCharacterJobRepository;
import fr.emu129.application.fake.InMemoryCharacterQuestRepository;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryItemTemplates;
import fr.emu129.application.fake.InMemoryJobCatalog;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemorySpellbookRepository;
import fr.emu129.application.fake.InMemoryTitleRepository;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.achievement.AchievementOverview;
import fr.emu129.application.port.in.achievement.AchievementsUseCase.ClaimResult;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.QuestNotification;
import fr.emu129.application.service.character.Lives;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.character.Spellbooks;
import fr.emu129.application.service.character.Titles;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.job.Jobs;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.achievement.Achievement;
import fr.emu129.domain.achievement.Deed;
import fr.emu129.domain.achievement.Goal;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.character.Title;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.quest.QuestProgress;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;

class AchievementsTest {

    private static final int MAP = 7411;
    private static final int ASTRUB = 95;
    private static final int GIFT = 8336;
    private static final int LEVEL = 1;
    private static final int QUEST = 2;
    private static final int WALK = 3;
    private static final int BOSS_TRIAL = 4;

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final Inventories inventories = new Inventories(new InMemoryInventoryRepository(), characters, presence,
            new FixedExperience(), new Lives(characters, presence, new TestClock()));
    private final Progressions progressions = new Progressions(characters, presence, new FixedExperience(),
            new Spellbooks(new InMemorySpellbookRepository(), new FixedBreeds()), inventories);
    private final InMemoryTitleRepository titles = new InMemoryTitleRepository();
    private final InMemoryCharacterQuestRepository quests = new InMemoryCharacterQuestRepository();
    private final List<Achievement> catalog = new ArrayList<>(List.of(
            new Achievement(LEVEL, 10, List.of(new Achievement.Objective(11, new Goal.ReachLevel(2))), 0, Map.of(),
                    OptionalInt.of(131)),
            new Achievement(QUEST, 5, List.of(new Achievement.Objective(21, new Goal.FinishQuest(183)),
                    new Achievement.Objective(22, new Goal.ReachLevel(2))), 0, Map.of(), OptionalInt.empty()),
            new Achievement(WALK, 1, List.of(new Achievement.Objective(31, new Goal.DiscoverSubarea(ASTRUB))), 50,
                    Map.of(GIFT, 10), OptionalInt.empty()),
            new Achievement(BOSS_TRIAL, 1, List.of(new Achievement.Objective(41,
                    new Goal.BossInTrial(Set.of(1001), 112))), 0, Map.of(), OptionalInt.empty())));
    private final Achievements achievements = new Achievements(() -> catalog, new InMemoryAchievementRepository(),
            presence, progressions, new Titles(List::of, titles, characters, presence),
            new Gifts(new InMemoryItemTemplates().save(new ItemTemplate(GIFT, "Petit cadeau", 89,
                    ItemSuperType.RESOURCE, 1, 1, 1, List.of())), inventories, new SplittableRandom(1)),
            new Jobs(new InMemoryJobCatalog(), new InMemoryCharacterJobRepository(), presence, inventories, 1),
            quests, maps, new TestClock());
    private final RecordingConnection connection = new RecordingConnection();
    private final PlayerCharacter player;

    AchievementsTest() {
        maps.saveAll(List.of(new GameMap(MAP, "v", "", 15, 17, new MapCoordinates(0, 0, ASTRUB),
                "HhGaeaaaaa".repeat(479))));
        progressions.onDeed(achievements::witness);
        player = characters.add(new CharacterDraft(new AccountId(1), new CharacterName("Collectionneur"), Breed.IOP,
                Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(MAP, 100)));
    }

    private void enterGame() {
        new EnterGameService(maps, inventories, presence, new RecordingEventPublisher(), characters,
                new MapPosition(MAP, 100)).enterGame(player, connection);
        connection.received().clear();
    }

    private <T extends GameNotification> List<T> received(Class<T> type) {
        return connection.received().stream().filter(type::isInstance).map(type::cast).toList();
    }

    @Test
    void whatTheCharacterAlreadyIsCountsWhenHeEntersTheGame() {
        progressions.changeLevel(player.id(), new Level(5));
        quests.save(player.id(), new QuestProgress(183, 348, Set.of(), true));

        AchievementOverview overview = achievements.overview(player.id());

        assertThat(overview.score()).isEqualTo(15);
        assertThat(overview.earned()).extracting(AchievementOverview.Earned::achievementId,
                        AchievementOverview.Earned::rewardAvailable)
                .containsExactlyInAnyOrder(tuple(LEVEL, true),
                        tuple(QUEST, false));
        assertThat(connection.received()).isEmpty();
    }

    @Test
    void startedObjectivesAreShown() {
        progressions.changeLevel(player.id(), new Level(5));

        assertThat(achievements.overview(player.id()).started()).containsExactly(Map.entry(QUEST, Map.of(22, 1)));
    }

    @Test
    void thePlayerSeesHisObjectivesAdvanceAndHisAchievementsCompleted() {
        enterGame();
        achievements.mapDiscovered(player.id(), MAP);
        achievements.mapDiscovered(player.id(), MAP);

        assertThat(received(QuestNotification.AchievementAdvanced.class))
                .containsExactly(new QuestNotification.AchievementAdvanced(WALK, 31, 1));
        assertThat(received(QuestNotification.AchievementCompleted.class)).singleElement().satisfies(completed -> {
            assertThat(completed.achievementId()).isEqualTo(WALK);
            assertThat(completed.rewardAvailable()).isTrue();
            assertThat(completed.score()).isEqualTo(1);
        });
    }

    @Test
    void aRewardIsReceivedOnceAndTheTitleIsNotWorn() {
        enterGame();
        titles.grantAndWear(player.id(), new Title(8));
        progressions.changeLevel(player.id(), new Level(5));
        long before = progressions.find(player.id()).orElseThrow().progress().experience();
        achievements.mapDiscovered(player.id(), MAP);

        assertThat(achievements.claim(player.id(), OptionalInt.of(BOSS_TRIAL))).isEqualTo(ClaimResult.NOTHING);
        assertThat(achievements.claim(player.id(), OptionalInt.empty())).isEqualTo(ClaimResult.CLAIMED);
        assertThat(achievements.claim(player.id(), OptionalInt.empty())).isEqualTo(ClaimResult.NOTHING);

        assertThat(received(QuestNotification.AchievementRewarded.class))
                .extracting(QuestNotification.AchievementRewarded::achievementId).containsExactly(LEVEL, WALK);
        assertThat(titles.owned(player.id())).containsExactly(new Title(8), new Title(131));
        assertThat(titles.worn(player.id())).contains(new Title(8));
        assertThat(inventories.of(player.id()).carried(GIFT)).isEqualTo(10);
        assertThat(progressions.find(player.id()).orElseThrow().progress().experience()).isEqualTo(before + 50);
    }

    @Test
    void lockedExperienceIsNeverLost() {
        enterGame();
        achievements.mapDiscovered(player.id(), MAP);
        progressions.lockExperience(player.id(), true);

        assertThat(achievements.claim(player.id(), OptionalInt.of(WALK))).isEqualTo(ClaimResult.EXPERIENCE_LOCKED);

        progressions.lockExperience(player.id(), false);
        assertThat(achievements.claim(player.id(), OptionalInt.of(WALK))).isEqualTo(ClaimResult.CLAIMED);
    }

    @Test
    void noRewardDuringAFight() {
        enterGame();
        achievements.mapDiscovered(player.id(), MAP);
        presence.place(presence.find(player.id()).orElseThrow().inFight(true));

        assertThat(achievements.claim(player.id(), OptionalInt.empty())).isEqualTo(ClaimResult.FIGHTING);
    }

    @Test
    void aGuardianAsksForTheTrialsOneOfThePlayersLacks() {
        assertThat(achievements.trialsAgainst(1001, Set.of(player.id()))).containsExactly(Map.entry(112, BOSS_TRIAL));
        assertThat(achievements.trialsAgainst(31, Set.of(player.id()))).isEmpty();

        achievements.witness(player.id(), new Deed.MonstersDefeated(Map.of(1001, 1), 0, 0,
                Set.of(112), Set.of()));

        assertThat(achievements.trialsAgainst(1001, Set.of(player.id()))).isEmpty();
    }

    @Test
    void aGameMasterGrantsAnAchievementThatBringsItsRewardAndTakesItBack() {
        enterGame();
        Achievement walk = achievements.find(WALK).orElseThrow();

        assertThat(achievements.grant(player.id(), walk)).isTrue();
        assertThat(achievements.grant(player.id(), walk)).as("only once").isFalse();

        assertThat(received(QuestNotification.AchievementCompleted.class)).singleElement()
                .satisfies(completed -> assertThat(completed.rewardAvailable()).isTrue());
        assertThat(achievements.scoreOf(player.id())).isEqualTo(1);
        assertThat(achievements.forget(player.id(), walk)).isTrue();
        assertThat(achievements.forget(player.id(), walk)).isFalse();
        assertThat(achievements.scoreOf(player.id())).isZero();
        achievements.mapDiscovered(player.id(), MAP);
        assertThat(achievements.scoreOf(player.id())).as("it can be earned again").isEqualTo(1);
    }
}
