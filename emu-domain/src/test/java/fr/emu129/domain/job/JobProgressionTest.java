package fr.emu129.domain.job;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

class JobProgressionTest {

    private static final JobExperienceTable TABLE = new JobExperienceTable(List.of(0L, 50L, 140L, 271L));

    @Test
    void experienceRaisesTheLevel() {
        CharacterJob job = CharacterJob.learned(2).gain(150, TABLE);

        assertThat(job.level()).isEqualTo(3);
        assertThat(job.experience()).isEqualTo(150);
        assertThat(TABLE.floorOf(3)).isEqualTo(140);
        assertThat(TABLE.ceilingOf(3)).isEqualTo(271);
    }

    @Test
    void theLastLevelGainsNothingMore() {
        CharacterJob job = CharacterJob.learned(2).atLevel(4, TABLE);

        assertThat(job.gain(1000, TABLE)).isEqualTo(job);
        assertThat(TABLE.ceilingOf(4)).isEqualTo(271);
    }

    @Test
    void harvestsGrowWithTheLevel() {
        JobSkill ash = new JobSkill(6, 2, JobSkill.Kind.HARVEST, 1, 1, 2, true, 10);
        JobSkill chestnut = new JobSkill(39, 2, JobSkill.Kind.HARVEST, 10, 1, 2, true, 15);
        JobSkill gudgeon = new JobSkill(124, 36, JobSkill.Kind.HARVEST, 1, 1, 1, false, 10);

        assertThat(ash.minQuantityAt(1)).isEqualTo(1);
        assertThat(ash.maxQuantityAt(10)).isEqualTo(4);
        assertThat(chestnut.minQuantityAt(10)).isEqualTo(1);
        assertThat(chestnut.maxQuantityAt(20)).isEqualTo(4);
        assertThat(gudgeon.maxQuantityAt(100)).isEqualTo(1);
        assertThat(ash.harvestMillisAt(1)).isEqualTo(11_900);
        assertThat(ash.harvestMillisAt(100)).isEqualTo(2_000);
    }

    @Test
    void workshopsGainSlotsAndChanceWithTheLevel() {
        assertThat(Crafting.slots(1)).isEqualTo(2);
        assertThat(Crafting.slots(10)).isEqualTo(3);
        assertThat(Crafting.slots(40)).isEqualTo(5);
        assertThat(Crafting.slots(99)).isEqualTo(7);
        assertThat(Crafting.slots(100)).isEqualTo(9);
        assertThat(Crafting.fullSlotsChance(5)).isEqualTo(50);
        assertThat(Crafting.fullSlotsChance(10)).isEqualTo(54);
        assertThat(Crafting.fullSlotsChance(100)).isEqualTo(99);
    }

    @Test
    void recipesAreSafeWithTwoEmptySlotsAndGiveLessExperienceWhenTooSimple() {
        assertThat(Crafting.successChance(1, 1)).as("2 slots at level 1").isEqualTo(50);
        assertThat(Crafting.successChance(40, 3)).as("5 slots at level 40").isEqualTo(100);
        assertThat(Crafting.successChance(40, 4)).isEqualTo(69);
        assertThat(Crafting.experience(1, 2)).isEqualTo(10);
        assertThat(Crafting.experience(60, 2)).isZero();
        assertThat(Crafting.experience(40, 5)).isEqualTo(100);
        assertThat(Crafting.experience(100, 8)).isZero();
    }
}
