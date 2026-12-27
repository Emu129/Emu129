package fr.emu129.domain.achievement;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;

import org.junit.jupiter.api.Test;

class AchievementJournalTest {

    private static final Instant NOW = Instant.ofEpochMilli(1_000);
    private static final int BOSS = 1001;
    private static final int NEST = 447;

    private final AchievementJournal journal = new AchievementJournal(Map.of(), Map.of());

    /** Un succès dont les objectifs portent les numéros id * 10, id * 10 + 1… */
    private static Achievement achievement(int id, int score, long experience, Goal... goals) {
        return new Achievement(id, score, Arrays.stream(goals)
                .map(goal -> new Achievement.Objective(id * 10 + Arrays.asList(goals).indexOf(goal), goal)).toList(),
                experience, Map.of(), OptionalInt.empty());
    }

    private static Deed.MonstersDefeated fight(Map<Integer, Integer> defeated, int subarea, int challenges,
                                               Set<Integer> trials, Set<Integer> worn) {
        return new Deed.MonstersDefeated(defeated, subarea, challenges, trials, worn);
    }

    private int progress(Goal goal, Deed... deeds) {
        int progress = 0;
        for (Deed deed : deeds) {
            progress = goal.after(progress, deed);
        }
        return progress;
    }

    @Test
    void anAchievementIsEarnedOnceAllItsObjectivesAreMet() {
        List<Achievement> all = List.of(achievement(1, 10, 500, new Goal.BossInDungeon(Set.of(BOSS), Set.of(NEST)),
                new Goal.ReachLevel(10)));

        AchievementJournal.Changes level = journal.witness(all, new Deed.LevelReached(12), NOW);
        assertThat(level.advanced()).containsExactly(new AchievementJournal.Advanced(1, 11, 1));
        assertThat(level.completed()).isEmpty();
        assertThat(journal.witness(all, new Deed.LevelReached(13), NOW).isEmpty()).as("already met").isTrue();

        AchievementJournal.Changes victory = journal.witness(all,
                fight(Map.of(BOSS, 1), NEST, 0, Set.of(), Set.of()), NOW);
        assertThat(victory.completed()).containsExactly(all.getFirst());
        assertThat(journal.find(1)).contains(new AchievementJournal.Earned(NOW, false));
        assertThat(journal.score(all)).isEqualTo(10);
        assertThat(journal.witness(all, new Deed.LevelReached(14), NOW).isEmpty()).isTrue();

        assertThat(journal.claim(1)).isTrue();
        assertThat(journal.claim(1)).as("only once").isFalse();
        assertThat(journal.claim(2)).as("not earned").isFalse();
    }

    @Test
    void anAchievementAndItsPointsCanEarnOthers() {
        List<Achievement> all = List.of(
                achievement(3, 0, 0, new Goal.ReachPoints(30)),
                achievement(2, 20, 0, new Goal.EarnAchievement(1)),
                achievement(1, 10, 0, new Goal.FinishQuest(183)));

        AchievementJournal.Changes changes = journal.witness(all, new Deed.QuestFinished(183), NOW);

        assertThat(changes.completed()).extracting(Achievement::id).containsExactly(1, 2, 3);
        assertThat(journal.find(1).orElseThrow().claimed()).as("no reward to claim").isTrue();
    }

    @Test
    void progressStopsAtItsTarget() {
        List<Achievement> all = List.of(achievement(1, 1, 0, new Goal.DefeatMonsters(Set.of(), 5),
                new Goal.ReachLevel(200)));

        journal.witness(all, fight(Map.of(31, 3), 0, 0, Set.of(), Set.of()), NOW);
        assertThat(journal.progressOf(10)).isEqualTo(3);
        journal.witness(all, fight(Map.of(31, 3, 34, 1), 0, 0, Set.of(), Set.of()), NOW);
        assertThat(journal.progressOf(10)).isEqualTo(5);
    }

    @Test
    void fightGoals() {
        Deed boss = fight(Map.of(BOSS, 1, 31, 4), NEST, 1, Set.of(112), Set.of(13106));

        assertThat(progress(new Goal.BossInTrial(Set.of(BOSS), 112), boss)).isEqualTo(1);
        assertThat(progress(new Goal.BossInTrial(Set.of(BOSS), 88), boss)).as("another trial").isZero();
        assertThat(progress(new Goal.BossInTrial(Set.of(928), 112), boss)).as("another boss").isZero();
        assertThat(progress(new Goal.BossInDungeon(Set.of(BOSS), Set.of(1)), boss)).as("elsewhere").isZero();
        assertThat(progress(new Goal.DefeatInChallenge(Set.of(31)), boss)).isEqualTo(1);
        assertThat(progress(new Goal.DefeatInChallenge(Set.of(31)),
                fight(Map.of(31, 1), NEST, 0, Set.of(), Set.of()))).as("no challenge").isZero();
        assertThat(progress(new Goal.DefeatMonsters(Set.of(31), 100), boss, boss)).isEqualTo(8);
        assertThat(progress(new Goal.DefeatWearing(Set.of(13106), Set.of(), 50), boss)).isEqualTo(5);
        assertThat(progress(new Goal.DefeatWearing(Set.of(8169), Set.of(BOSS), 1), boss)).as("not worn").isZero();
        assertThat(progress(new Goal.SucceedChallenges(10), boss, boss)).isEqualTo(4);
    }

    @Test
    void peacefulGoals() {
        assertThat(progress(new Goal.DiscoverSubarea(9), new Deed.MapDiscovered(1, 9))).isEqualTo(1);
        assertThat(progress(new Goal.DiscoverSubarea(9), new Deed.MapDiscovered(9, 1))).isZero();
        assertThat(progress(new Goal.DiscoverMap(9), new Deed.MapDiscovered(9, 1))).isEqualTo(1);
        assertThat(progress(new Goal.PractiseJobs(3, 100), new Deed.JobsPractised(List.of(100, 99, 100)),
                new Deed.JobsPractised(List.of(100)))).as("a forgotten job still counts").isEqualTo(2);
        assertThat(progress(new Goal.Harvest(10), new Deed.ResourceHarvested())).isEqualTo(1);
        assertThat(progress(new Goal.Craft(10, false), new Deed.ItemCrafted(false), new Deed.ItemCrafted(true)))
                .isEqualTo(2);
        assertThat(progress(new Goal.Craft(1, true), new Deed.ItemCrafted(false))).isZero();
        assertThat(progress(new Goal.HireCrafter(1), new Deed.CrafterHired())).isEqualTo(1);
        assertThat(progress(new Goal.MergeRunes(10), new Deed.RuneMerged())).isEqualTo(1);
        assertThat(progress(new Goal.CrushRunes(10), new Deed.RunesCrushed(4))).isEqualTo(4);
        assertThat(progress(new Goal.ConsumeItems(Set.of(8168), 5), new Deed.ItemConsumed(8168),
                new Deed.ItemConsumed(1))).isEqualTo(1);
        assertThat(progress(new Goal.FreeMounts(1), new Deed.MountFreed())).isEqualTo(1);
        assertThat(progress(new Goal.CastrateMounts(1), new Deed.MountCastrated())).isEqualTo(1);
        assertThat(progress(new Goal.MateMounts(1), new Deed.MountMated())).isEqualTo(1);
        assertThat(progress(new Goal.BreedMounts(10), new Deed.MountBorn(38))).isEqualTo(1);
        assertThat(progress(new Goal.BreedMount(38), new Deed.MountBorn(38))).isEqualTo(1);
        assertThat(progress(new Goal.CaptureMount(6), new Deed.MountCaptured(6))).isEqualTo(1);
        assertThat(progress(new Goal.CaptureMount(6), new Deed.MountCaptured(1))).isZero();
        assertThat(progress(new Goal.BreedMount(33), new Deed.MountBorn(38))).isZero();
        assertThat(progress(new Goal.OutOfReach(27, 1), new Deed.LevelReached(200))).isZero();
    }
}
