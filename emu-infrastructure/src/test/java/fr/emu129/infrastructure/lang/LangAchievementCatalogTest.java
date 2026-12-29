package fr.emu129.infrastructure.lang;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import fr.emu129.domain.achievement.Achievement;
import fr.emu129.domain.achievement.Goal;

class LangAchievementCatalogTest {

    @TempDir
    Path directory;

    @Test
    void readsTheAchievementsOfTheClient() {
        List<Achievement> all = LangAchievementCatalog.french(Path.of("..", "lang")).all();

        assertThat(all).hasSize(722);
        assertThat(all).filteredOn(achievement -> achievement.id() == 543).singleElement()
                .satisfies(level -> assertThat(level.objectives()).extracting(Achievement.Objective::goal)
                        .containsExactly(new Goal.ReachLevel(10)));
        assertThat(all).filteredOn(achievement -> achievement.id() == 561).singleElement().satisfies(reward -> {
            assertThat(reward.title()).isEqualTo(OptionalInt.of(136));
            assertThat(reward.items()).isEqualTo(Map.of(13599, 1));
        });
        Set<Integer> objectives = new HashSet<>();
        all.forEach(achievement -> achievement.objectives().forEach(objective ->
                assertThat(objectives.add(objective.id())).as("objective of one achievement").isTrue()));
        assertThat(all).flatExtracting(Achievement::objectives).extracting(Achievement.Objective::goal)
                .contains(new Goal.BossInTrial(Set.of(1001), 112), new Goal.DiscoverSubarea(445),
                        new Goal.PractiseJobs(3, 100), new Goal.DefeatMonsters(Set.of(), 10_000));
    }

    @Test
    void theResourceProtectorsCountForTheirAchievements() {
        List<Achievement> all = LangAchievementCatalog.french(Path.of("..", "lang")).all();

        assertThat(all).filteredOn(achievement -> achievement.id() == 632).singleElement()
                .satisfies(lands -> assertThat(lands.objectives()).extracting(Achievement.Objective::goal)
                        .singleElement().isInstanceOfSatisfying(Goal.DefeatMonsters.class, goal -> {
                            assertThat(goal.count()).isEqualTo(25);
                            assertThat(goal.monsters()).hasSize(57).contains(684, 739, 782);
                        }));
    }

    @Test
    void theMissionsOfFelixCountForTheirAchievement() {
        List<Achievement> all = LangAchievementCatalog.french(Path.of("..", "lang")).all();

        assertThat(all).filteredOn(achievement -> achievement.id() == 718).singleElement()
                .satisfies(service -> assertThat(service.objectives()).extracting(Achievement.Objective::goal)
                        .singleElement().isInstanceOfSatisfying(Goal.FinishQuests.class, goal -> {
                            assertThat(goal.count()).isEqualTo(10);
                            assertThat(goal.questIds()).hasSize(29).contains(495, 523);
                        }));
    }

    @Test
    void hasNoAchievementWithoutTheFile() {
        assertThat(new LangAchievementCatalog(directory.resolve("absent.txt")).all()).isEmpty();
    }

    @Test
    void namesTheAchievements() {
        assertThat(LangAchievementCatalog.french(Path.of("..", "lang")).names()).containsEntry(543, "Niveau 10");
    }
}
