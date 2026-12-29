package fr.emu129.domain.character;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.world.MapPosition;

class ProgressionTest {

    private static final ExperienceTable TABLE = ExperienceTable.of(Map.of(1, 0L, 2, 110L, 3, 650L));

    private static PlayerCharacter character(Breed breed, int level) {
        return new PlayerCharacter(new CharacterId(1), new AccountId(1), new CharacterName("Testeur"), breed,
                Gender.MALE, new Level(level), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(1, 1));
    }

    @Test
    void experienceTableGivesFloorAndCeiling() {
        assertThat(TABLE.floorOf(new Level(2))).isEqualTo(110);
        assertThat(TABLE.ceilingOf(new Level(2))).isEqualTo(650);
        assertThat(TABLE.ceilingOf(new Level(3))).isEqualTo(-1);
        assertThat(ExperienceTable.empty().floorOf(new Level(50))).isZero();
        assertThat(TABLE.floorsByLevel()).containsEntry(3, 650L).hasSize(3);
    }

    @Test
    void experienceTableMustBeCompleteAndIncreasing() {
        assertThatThrownBy(() -> ExperienceTable.of(Map.of(1, 0L, 3, 650L)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ExperienceTable.of(Map.of(1, 10L, 2, 5L)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void startingProgressGrantsPointsForEachGainedLevel() {
        assertThat(Progress.startingAt(new Level(1), TABLE, LevelGains.CLASSIC)).isEqualTo(new Progress(0, 0, 0));
        assertThat(Progress.startingAt(new Level(3), TABLE, LevelGains.CLASSIC)).isEqualTo(new Progress(650, 10, 2));
    }

    @Test
    void characteristicsFollowLevelAndBreed() {
        Characteristics novice = Characteristics.of(character(Breed.IOP, 1));
        assertThat(novice.maxLife()).isEqualTo(50);
        assertThat(novice.life()).isEqualTo(50);
        assertThat(novice.actionPoints()).isEqualTo(6);
        assertThat(novice.movementPoints()).isEqualTo(3);
        assertThat(novice.prospection()).isEqualTo(100);

        Characteristics veteran = Characteristics.of(character(Breed.ENUTROF, 100));
        assertThat(veteran.maxLife()).isEqualTo(545);
        assertThat(veteran.actionPoints()).isEqualTo(7);
        assertThat(veteran.prospection()).isEqualTo(120);
        assertThat(veteran.initiative()).isEqualTo(123);
        assertThat(Characteristics.of(character(Breed.SACRIER, 100)).initiative()).isEqualTo(61);
    }

    @Test
    void investedPointsFollowTheBreedTiers() {
        BoostCosts costs = BoostCosts.of(Map.of(Characteristic.STRENGTH, List.of(
                new BoostCosts.Tier(0, 1, 1), new BoostCosts.Tier(2, 3, 1))));
        PlayerCharacter character = character(Breed.IOP, 1).atLevel(new Level(2), TABLE, LevelGains.CLASSIC);
        assertThat(character.progress().characteristicPoints()).isEqualTo(5);

        PlayerCharacter twice = character.boost(Characteristic.STRENGTH, costs).orElseThrow()
                .boost(Characteristic.STRENGTH, costs).orElseThrow();
        assertThat(twice.baseCharacteristics().get(Characteristic.STRENGTH)).isEqualTo(2);
        assertThat(twice.progress().characteristicPoints()).isEqualTo(3);

        PlayerCharacter expensive = twice.boost(Characteristic.STRENGTH, costs).orElseThrow();
        assertThat(expensive.baseCharacteristics().get(Characteristic.STRENGTH)).isEqualTo(3);
        assertThat(expensive.progress().characteristicPoints()).isZero();
        assertThat(expensive.boost(Characteristic.STRENGTH, costs)).isEmpty();
        assertThat(Characteristics.of(expensive).total(fr.emu129.domain.character.Stat.STRENGTH)).isEqualTo(3);
        assertThat(Characteristics.of(expensive).maxPods()).isEqualTo(1015);
    }

    @Test
    void aCharacteristicIsRaisedManyTimesAtOnceAcrossTiers() {
        BoostCosts costs = BoostCosts.of(Map.of(Characteristic.STRENGTH, List.of(
                new BoostCosts.Tier(0, 1, 1), new BoostCosts.Tier(2, 2, 1))));
        PlayerCharacter character = character(Breed.IOP, 1).atLevel(new Level(2), TABLE, LevelGains.CLASSIC);

        PlayerCharacter limited = character.boost(Characteristic.STRENGTH, costs, 2).orElseThrow();
        assertThat(limited.baseCharacteristics().get(Characteristic.STRENGTH)).isEqualTo(2);
        assertThat(limited.progress().characteristicPoints()).isEqualTo(3);

        PlayerCharacter everything = character.boost(Characteristic.STRENGTH, costs, 1_000).orElseThrow();
        assertThat(everything.baseCharacteristics().get(Characteristic.STRENGTH)).isEqualTo(3);
        assertThat(everything.progress().characteristicPoints()).isEqualTo(1);

        assertThat(everything.boost(Characteristic.STRENGTH, costs, 1_000)).isEmpty();
        assertThat(character.boost(Characteristic.STRENGTH, costs, 0)).isEmpty();
    }

    @Test
    void sacrierVitalityGivesTwoLifePerPoint() {
        BoostCosts costs = BoostCosts.of(Map.of(Characteristic.VITALITY, List.of(new BoostCosts.Tier(0, 1, 2))));
        PlayerCharacter sacrier = character(Breed.SACRIER, 2).atLevel(new Level(3), TABLE, LevelGains.CLASSIC)
                .boost(Characteristic.VITALITY, costs).orElseThrow();
        assertThat(sacrier.baseCharacteristics().get(Characteristic.VITALITY)).isEqualTo(2);
        assertThat(Characteristics.of(sacrier).maxLife()).isEqualTo(62);
    }

    @Test
    void raisingTheLevelAddsPointsAndKeepsInvestments() {
        PlayerCharacter invested = character(Breed.IOP, 1).atLevel(new Level(2), TABLE, LevelGains.CLASSIC)
                .boost(Characteristic.AGILITY, BoostCosts.DEFAULT).orElseThrow();
        PlayerCharacter raised = invested.atLevel(new Level(3), TABLE, LevelGains.CLASSIC);
        assertThat(raised.level().value()).isEqualTo(3);
        assertThat(raised.progress()).isEqualTo(new Progress(650, 9, 2));
        assertThat(raised.baseCharacteristics().get(Characteristic.AGILITY)).isEqualTo(1);
    }

    @Test
    void loweringTheLevelResetsInvestmentsAndPoints() {
        PlayerCharacter invested = character(Breed.IOP, 1).atLevel(new Level(3), TABLE, LevelGains.CLASSIC)
                .boost(Characteristic.AGILITY, BoostCosts.DEFAULT).orElseThrow()
                .spendingSpellPoints(1);
        PlayerCharacter lowered = invested.atLevel(new Level(2), TABLE, LevelGains.CLASSIC);
        assertThat(lowered.level().value()).isEqualTo(2);
        assertThat(lowered.progress()).isEqualTo(new Progress(110, 5, 1));
        assertThat(lowered.baseCharacteristics()).isEqualTo(BaseCharacteristics.NONE);
    }

    @Test
    void scrollPointsSurviveAResetOfTheInvestments() {
        PlayerCharacter scrolled = character(Breed.IOP, 1).atLevel(new Level(3), TABLE, LevelGains.CLASSIC)
                .gainingCharacteristic(Characteristic.AGILITY, 12)
                .boost(Characteristic.AGILITY, BoostCosts.DEFAULT).orElseThrow();
        assertThat(scrolled.baseCharacteristics().get(Characteristic.AGILITY)).isEqualTo(13);
        assertThat(scrolled.baseCharacteristics().scrolled(Characteristic.AGILITY)).isEqualTo(12);

        BaseCharacteristics onlyScrolls = BaseCharacteristics.NONE.plusScrolled(Characteristic.AGILITY, 12);
        assertThat(scrolled.withCharacteristicsReset(LevelGains.CLASSIC).baseCharacteristics()).isEqualTo(onlyScrolls);
        assertThat(scrolled.atLevel(new Level(2), TABLE, LevelGains.CLASSIC).baseCharacteristics()).isEqualTo(onlyScrolls);
    }

    @Test
    void forgettingEverythingLosesTheScrollsToo() {
        PlayerCharacter scrolled = character(Breed.IOP, 1).atLevel(new Level(3), TABLE, LevelGains.CLASSIC)
                .gainingCharacteristic(Characteristic.AGILITY, 12)
                .boost(Characteristic.STRENGTH, BoostCosts.DEFAULT, 4).orElseThrow();

        PlayerCharacter forgetful = scrolled.withCharacteristicsForgotten(LevelGains.CLASSIC);
        assertThat(forgetful.baseCharacteristics()).isEqualTo(BaseCharacteristics.NONE);
        assertThat(forgetful.progress().characteristicPoints()).isEqualTo(10);
    }

    @Test
    void cappingGivesBackWhatWasInvestedAboveTheLimit() {
        BoostCosts costs = BoostCosts.of(Map.of(Characteristic.STRENGTH, List.of(
                new BoostCosts.Tier(0, 1, 1), new BoostCosts.Tier(2, 3, 1)),
                Characteristic.VITALITY, List.of(new BoostCosts.Tier(0, 1, 2))));
        PlayerCharacter invested = character(Breed.IOP, 1).atLevel(new Level(4), TABLE, LevelGains.CLASSIC)
                .gainingCharacteristic(Characteristic.AGILITY, 1)
                .boost(Characteristic.STRENGTH, costs, 4).orElseThrow()
                .boost(Characteristic.VITALITY, costs, 2).orElseThrow();
        assertThat(invested.progress().characteristicPoints()).isEqualTo(5);

        PlayerCharacter capped = invested.withCharacteristicsCappedAt(2, costs);
        assertThat(capped.baseCharacteristics().get(Characteristic.STRENGTH)).isEqualTo(2);
        assertThat(capped.baseCharacteristics().get(Characteristic.VITALITY)).isEqualTo(2);
        assertThat(capped.baseCharacteristics().scrolled(Characteristic.AGILITY)).isEqualTo(1);
        assertThat(capped.progress().characteristicPoints()).as("two at 3 points, one at 1").isEqualTo(12);
    }
}
