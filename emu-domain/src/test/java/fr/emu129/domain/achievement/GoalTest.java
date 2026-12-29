package fr.emu129.domain.achievement;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** Les objectifs des succès : ce qu'il faut atteindre, et ce que chaque fait d'un personnage y ajoute. */
class GoalTest {

    private static final int TARGET = 7;

    static Stream<Arguments> counted() {
        return Stream.of(
                Arguments.of(new Goal.DefeatMonsters(Set.of(31), TARGET)),
                Arguments.of(new Goal.DefeatWearing(Set.of(1), Set.of(31), TARGET)),
                Arguments.of(new Goal.SucceedChallenges(TARGET)),
                Arguments.of(new Goal.PractiseJobs(TARGET, 100)),
                Arguments.of(new Goal.Harvest(TARGET)),
                Arguments.of(new Goal.Craft(TARGET, false)),
                Arguments.of(new Goal.HireCrafter(TARGET)),
                Arguments.of(new Goal.MergeRunes(TARGET)),
                Arguments.of(new Goal.CrushRunes(TARGET)),
                Arguments.of(new Goal.ConsumeItems(Set.of(1), TARGET)),
                Arguments.of(new Goal.FreeMounts(TARGET)),
                Arguments.of(new Goal.CastrateMounts(TARGET)),
                Arguments.of(new Goal.MateMounts(TARGET)),
                Arguments.of(new Goal.BreedMounts(TARGET)),
                Arguments.of(new Goal.FinishQuests(Set.of(495, 496), TARGET)),
                Arguments.of(new Goal.OutOfReach(99, TARGET)));
    }

    static Stream<Arguments> single() {
        return Stream.of(
                Arguments.of(new Goal.BossInTrial(Set.of(31), 3)),
                Arguments.of(new Goal.BossInDungeon(Set.of(31), Set.of())),
                Arguments.of(new Goal.DefeatInChallenge(Set.of(31))),
                Arguments.of(new Goal.EarnAchievement(5)),
                Arguments.of(new Goal.ReachPoints(100)),
                Arguments.of(new Goal.FinishQuest(183)),
                Arguments.of(new Goal.ReachLevel(60)),
                Arguments.of(new Goal.DiscoverMap(7411)),
                Arguments.of(new Goal.DiscoverSubarea(95)),
                Arguments.of(new Goal.BreedMount(3)),
                Arguments.of(new Goal.CaptureMount(3)));
    }

    @ParameterizedTest
    @MethodSource("counted")
    void aCountedGoalIsReachedAtItsCount(Goal goal) {
        assertThat(goal.target()).isEqualTo(TARGET);
    }

    @ParameterizedTest
    @MethodSource("single")
    void anyOtherGoalIsReachedAtOnce(Goal goal) {
        assertThat(goal.target()).isEqualTo(1);
    }

    @Test
    void pointsAndLevelsAreReachedFromTheirThreshold() {
        assertThat(new Goal.ReachPoints(100).after(0, new Deed.PointsReached(99))).isZero();
        assertThat(new Goal.ReachPoints(100).after(0, new Deed.PointsReached(100))).isEqualTo(1);
        assertThat(new Goal.ReachLevel(60).after(0, new Deed.LevelReached(59))).isZero();
        assertThat(new Goal.ReachLevel(60).after(0, new Deed.LevelReached(60))).isEqualTo(1);
        assertThat(new Goal.ReachLevel(60).after(0, new Deed.PointsReached(60))).isZero();
    }

    @Test
    void aGoalMetTwiceStaysDone() {
        assertThat(new Goal.FinishQuest(183).after(1, new Deed.QuestFinished(183))).isEqualTo(1);
        assertThat(new Goal.FinishQuest(183).after(0, new Deed.QuestFinished(184))).isZero();
        assertThat(new Goal.EarnAchievement(5).after(0, new Deed.AchievementEarned(5))).isEqualTo(1);
        assertThat(new Goal.EarnAchievement(5).after(0, new Deed.AchievementEarned(6))).isZero();
        assertThat(new Goal.DiscoverMap(7411).after(0, new Deed.MapDiscovered(7411, 1))).isEqualTo(1);
        assertThat(new Goal.DiscoverMap(7411).after(0, new Deed.MapDiscovered(7412, 1))).isZero();
        assertThat(new Goal.DiscoverSubarea(95).after(0, new Deed.MapDiscovered(1, 95))).isEqualTo(1);
        assertThat(new Goal.DiscoverSubarea(95).after(0, new Deed.MapDiscovered(95, 1))).isZero();
    }

    @Test
    void jobsCountOnlyFromTheWantedLevel() {
        Goal goal = new Goal.PractiseJobs(3, 100);

        assertThat(goal.after(0, new Deed.JobsPractised(List.of(99, 100, 100)))).isEqualTo(2);
        assertThat(goal.after(2, new Deed.JobsPractised(List.of(100)))).as("never goes back").isEqualTo(2);
        assertThat(goal.after(1, new Deed.ResourceHarvested())).isEqualTo(1);
    }

    @Test
    void repeatedDeedsAddUp() {
        assertThat(new Goal.Harvest(5).after(2, new Deed.ResourceHarvested())).isEqualTo(3);
        assertThat(new Goal.Harvest(5).after(2, new Deed.RuneMerged())).isEqualTo(2);
        assertThat(new Goal.HireCrafter(5).after(2, new Deed.CrafterHired())).isEqualTo(3);
        assertThat(new Goal.MergeRunes(5).after(2, new Deed.RuneMerged())).isEqualTo(3);
        assertThat(new Goal.CrushRunes(50).after(2, new Deed.RunesCrushed(10))).isEqualTo(12);
        assertThat(new Goal.FreeMounts(5).after(2, new Deed.MountFreed())).isEqualTo(3);
        assertThat(new Goal.CastrateMounts(5).after(2, new Deed.MountCastrated())).isEqualTo(3);
        assertThat(new Goal.MateMounts(5).after(2, new Deed.MountMated())).isEqualTo(3);
        assertThat(new Goal.BreedMounts(5).after(2, new Deed.MountBorn(3))).isEqualTo(3);
        assertThat(new Goal.FreeMounts(5).after(2, new Deed.MountMated())).isEqualTo(2);
        assertThat(new Goal.OutOfReach(99, 5).after(2, new Deed.MountMated())).isEqualTo(2);
    }

    @Test
    void craftingForACustomerIsItsOwnGoal() {
        assertThat(new Goal.Craft(5, false).after(0, new Deed.ItemCrafted(false))).isEqualTo(1);
        assertThat(new Goal.Craft(5, false).after(0, new Deed.ItemCrafted(true))).isEqualTo(1);
        assertThat(new Goal.Craft(5, true).after(0, new Deed.ItemCrafted(true))).isEqualTo(1);
        assertThat(new Goal.Craft(5, true).after(0, new Deed.ItemCrafted(false))).isZero();
        assertThat(new Goal.Craft(5, false).after(0, new Deed.CrafterHired())).isZero();
    }

    @Test
    void onlyTheListedItemsAndTheWantedMountCount() {
        assertThat(new Goal.ConsumeItems(Set.of(1, 2), 5).after(1, new Deed.ItemConsumed(2))).isEqualTo(2);
        assertThat(new Goal.ConsumeItems(Set.of(1, 2), 5).after(1, new Deed.ItemConsumed(3))).isEqualTo(1);
        assertThat(new Goal.BreedMount(3).after(0, new Deed.MountBorn(3))).isEqualTo(1);
        assertThat(new Goal.BreedMount(3).after(0, new Deed.MountBorn(4))).isZero();
        assertThat(new Goal.BreedMount(3).after(0, new Deed.MountCaptured(3))).isZero();
        assertThat(new Goal.CaptureMount(3).after(0, new Deed.MountCaptured(3))).isEqualTo(1);
        assertThat(new Goal.CaptureMount(3).after(0, new Deed.MountCaptured(4))).isZero();
        assertThat(new Goal.CaptureMount(3).after(0, new Deed.MountBorn(3))).isZero();
    }

    @Test
    void onlyTheQuestsOfThePoolCount() {
        Goal goal = new Goal.FinishQuests(Set.of(495, 496), TARGET);

        assertThat(goal.after(2, new Deed.QuestFinished(495))).isEqualTo(3);
        assertThat(goal.after(2, new Deed.QuestFinished(183))).isEqualTo(2);
        assertThat(goal.after(2, new Deed.LevelReached(200))).isEqualTo(2);
    }
}
