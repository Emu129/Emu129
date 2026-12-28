package fr.emu129.domain.job;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;

class JobOptionsTest {

    @Test
    void theConditionsAreThreeBitsAndTheSlotsGoFromTwoToEight() {
        assertThat(JobOptions.DEFAULT).isEqualTo(new JobOptions(0, 2));
        assertThat(JobOptions.areValid(0, 2)).isTrue();
        assertThat(JobOptions.areValid(7, 8)).isTrue();
        assertThat(JobOptions.areValid(-1, 2)).isFalse();
        assertThat(JobOptions.areValid(8, 2)).isFalse();
        assertThat(JobOptions.areValid(0, 1)).isFalse();
        assertThat(JobOptions.areValid(0, 9)).isFalse();
    }

    @Test
    void invalidOptionsAreRefused() {
        assertThatThrownBy(() -> new JobOptions(8, 2)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new JobOptions(0, 9)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void theExperienceTableStartsAtZeroAndNeverGoesDown() {
        assertThatThrownBy(() -> new JobExperienceTable(List.of())).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new JobExperienceTable(List.of(1L, 50L))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new JobExperienceTable(List.of(0L, 50L, 49L)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(new JobExperienceTable(List.of(0L, 50L, 50L)).maxLevel()).isEqualTo(3);
    }

    @Test
    void aLevelGoesFromItsFloorToTheFloorOfTheNext() {
        JobExperienceTable table = new JobExperienceTable(List.of(0L, 50L, 140L));

        assertThat(table.floorOf(1)).isZero();
        assertThat(table.floorOf(2)).isEqualTo(50);
        assertThat(table.floorOf(0)).isZero();
        assertThat(table.floorOf(9)).isEqualTo(140);
        assertThat(table.ceilingOf(1)).isEqualTo(50);
        assertThat(table.ceilingOf(2)).isEqualTo(140);
        assertThat(table.ceilingOf(3)).isEqualTo(140);
    }

    @Test
    void theLevelFollowsTheExperienceUpToTheLastOne() {
        JobExperienceTable table = new JobExperienceTable(List.of(0L, 50L, 140L));

        assertThat(table.levelFor(0)).isEqualTo(1);
        assertThat(table.levelFor(49)).isEqualTo(1);
        assertThat(table.levelFor(50)).isEqualTo(2);
        assertThat(table.levelFor(139)).isEqualTo(2);
        assertThat(table.levelFor(140)).isEqualTo(3);
        assertThat(table.levelFor(1_000_000)).isEqualTo(3);
    }

    @Test
    void aJobNeverGoesBeyondLevelOneHundred() {
        JobExperienceTable table = new JobExperienceTable(
                java.util.stream.LongStream.range(0, 150).map(level -> level * 10).boxed().toList());

        assertThat(table.maxLevel()).isEqualTo(100);
        assertThat(table.levelFor(5000)).isEqualTo(100);
        assertThat(table.floorOf(120)).isEqualTo(990);
    }
}
