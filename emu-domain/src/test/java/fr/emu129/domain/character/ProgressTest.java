package fr.emu129.domain.character;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;

import org.junit.jupiter.api.Test;

class ProgressTest {

    private static final ExperienceTable TABLE = ExperienceTable.of(Map.of(1, 0L, 2, 110L, 3, 650L, 4, 1500L));
    private static final Progress PROGRESS = new Progress(700, 12, 4);

    @Test
    void progressIsNeverNegative() {
        assertThat(new Progress(0, 0, 0).experience()).isZero();
        assertThatThrownBy(() -> new Progress(-1, 0, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Progress(0, -1, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Progress(0, 0, -1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aCharacterCreatedAtALevelHasItsExperienceAndThePointsOfEveryLevelGained() {
        assertThat(Progress.startingAt(new Level(1), TABLE, LevelGains.CLASSIC)).isEqualTo(new Progress(0, 0, 0));
        assertThat(Progress.startingAt(new Level(4), TABLE, LevelGains.CLASSIC)).isEqualTo(new Progress(1500, 15, 3));
    }

    @Test
    void eachLevelGainedGivesFiveCharacteristicPointsAndOneSpellPoint() {
        assertThat(PROGRESS.gainingLevels(3, 1500, LevelGains.CLASSIC)).isEqualTo(new Progress(1500, 27, 7));
        assertThat(PROGRESS.gainingLevels(0, 0, LevelGains.CLASSIC)).isEqualTo(PROGRESS);
        assertThatThrownBy(() -> PROGRESS.gainingLevels(-1, 0, LevelGains.CLASSIC))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void gainingLevelsNeverTakesExperienceBack() {
        assertThat(PROGRESS.gainingLevels(1, 650, LevelGains.CLASSIC).experience()).isEqualTo(700);
    }

    @Test
    void experienceOnlyGoesUp() {
        assertThat(PROGRESS.gainingExperience(50)).isEqualTo(new Progress(750, 12, 4));
        assertThat(PROGRESS.gainingExperience(-50)).isEqualTo(PROGRESS);
    }

    @Test
    void pointsAreSpentOnTheirOwnCounter() {
        assertThat(PROGRESS.spendingCharacteristicPoints(5)).isEqualTo(new Progress(700, 7, 4));
        assertThat(PROGRESS.spendingSpellPoints(3)).isEqualTo(new Progress(700, 12, 1));
        assertThatThrownBy(() -> PROGRESS.spendingSpellPoints(5)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PROGRESS.spendingCharacteristicPoints(13))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void givenPointsAddUpWithoutGoingBelowZeroNorOverflowing() {
        assertThat(PROGRESS.gainingPoints(3, 2)).isEqualTo(new Progress(700, 15, 6));
        assertThat(PROGRESS.gainingPoints(-20, -20)).isEqualTo(new Progress(700, 0, 0));
        assertThat(PROGRESS.gainingPoints(Integer.MAX_VALUE, Integer.MAX_VALUE))
                .isEqualTo(new Progress(700, Integer.MAX_VALUE, Integer.MAX_VALUE));
    }

    @Test
    void aResetGivesBackThePointsOfEveryLevelGained() {
        assertThat(PROGRESS.resettingCharacteristicPoints(new Level(11), LevelGains.CLASSIC))
                .isEqualTo(new Progress(700, 50, 4));
        assertThat(PROGRESS.resettingSpellPoints(new Level(11), LevelGains.CLASSIC))
                .isEqualTo(new Progress(700, 12, 10));
        assertThat(PROGRESS.resettingSpellPoints(new Level(1), LevelGains.CLASSIC))
                .isEqualTo(new Progress(700, 12, 0));
    }

    @Test
    void aServerChoosesWhatALevelGives() {
        LevelGains noSpellPoint = new LevelGains(4, 0);
        assertThat(Progress.startingAt(new Level(4), TABLE, noSpellPoint)).isEqualTo(new Progress(1500, 12, 0));
        assertThat(PROGRESS.gainingLevels(3, 1500, noSpellPoint)).isEqualTo(new Progress(1500, 24, 4));
        assertThat(PROGRESS.resettingSpellPoints(new Level(11), noSpellPoint)).isEqualTo(new Progress(700, 12, 0));
        assertThat(PROGRESS.resettingCharacteristicPoints(new Level(11), noSpellPoint))
                .isEqualTo(new Progress(700, 40, 4));
        assertThatThrownBy(() -> new LevelGains(-1, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new LevelGains(0, -1)).isInstanceOf(IllegalArgumentException.class);
    }
}
