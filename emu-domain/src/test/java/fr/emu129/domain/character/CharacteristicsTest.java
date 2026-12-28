package fr.emu129.domain.character;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.item.Stat;
import fr.emu129.domain.item.Stats;

class CharacteristicsTest {

    /** Des valeurs toutes différentes : une caractéristique comptée à la place d'une autre change le total. */
    private static final Stats GEAR = Stats.of(Map.of(Stat.VITALITY, 100, Stat.LIFE, 20, Stat.INITIATIVE, 30,
            Stat.STRENGTH, 10, Stat.CHANCE, 25, Stat.AGILITY, 7, Stat.INTELLIGENCE, 3, Stat.PROSPECTION, 9,
            Stat.PODS, 50));

    private static PlayerCharacter character(Breed breed, int level) {
        return new PlayerCharacter(new CharacterId(1), new AccountId(1), new CharacterName("Heros"), breed,
                Gender.MALE, new Level(level), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(1, 100));
    }

    @Test
    void aNewCharacterHasFiftyLifePointsSixActionPointsAndThreeMovementPoints() {
        Characteristics sheet = Characteristics.of(character(Breed.IOP, 1));

        assertThat(sheet.life()).isEqualTo(50);
        assertThat(sheet.maxLife()).isEqualTo(50);
        assertThat(sheet.actionPoints()).isEqualTo(6);
        assertThat(sheet.movementPoints()).isEqualTo(3);
        assertThat(sheet.summons()).isEqualTo(1);
        assertThat(sheet.initiative()).isZero();
        assertThat(sheet.prospection()).isEqualTo(100);
        assertThat(sheet.maxPods()).isEqualTo(1000);
    }

    @Test
    void eachLevelGivesFiveLifePointsAndTheHundredthASeventhActionPoint() {
        assertThat(Characteristics.of(character(Breed.IOP, 11)).maxLife()).isEqualTo(100);
        assertThat(Characteristics.of(character(Breed.IOP, 99)).actionPoints()).isEqualTo(6);
        assertThat(Characteristics.of(character(Breed.IOP, 100)).actionPoints()).isEqualTo(7);
    }

    @Test
    void vitalityAndLifeBonusesRaiseTheMaximumLife() {
        assertThat(Characteristics.of(character(Breed.IOP, 1), GEAR).maxLife()).isEqualTo(50 + 100 + 20);
    }

    @Test
    void lostLifeIsTakenFromTheMaximumButNeverDownToZero() {
        assertThat(Characteristics.of(character(Breed.IOP, 1).withLifeLost(20), GEAR).life()).isEqualTo(150);
        assertThat(Characteristics.of(character(Breed.IOP, 1).withLifeLost(49)).life()).isEqualTo(1);
        assertThat(Characteristics.of(character(Breed.IOP, 1).withLifeLost(5000)).life()).isEqualTo(1);
    }

    @Test
    void initiativeCountsAQuarterOfTheLifeGainedPlusTheFourElementsAndTheBonus() {
        assertThat(Characteristics.of(character(Breed.IOP, 1), GEAR).initiative())
                .isEqualTo(120 / 4 + 30 + 10 + 25 + 7 + 3);
    }

    @Test
    void aSacrierCountsOnlyAnEighthOfItsLife() {
        assertThat(Characteristics.of(character(Breed.SACRIER, 1), GEAR).initiative())
                .isEqualTo(120 / 8 + 30 + 10 + 25 + 7 + 3);
    }

    @Test
    void prospectionCountsATenthOfTheChanceAndAnEnutrofStartsHigher() {
        assertThat(Characteristics.of(character(Breed.IOP, 1), GEAR).prospection()).isEqualTo(100 + 9 + 2);
        assertThat(Characteristics.of(character(Breed.ENUTROF, 1), GEAR).prospection()).isEqualTo(120 + 9 + 2);
    }

    @Test
    void eachStrengthPointCarriesFivePodsMore() {
        assertThat(Characteristics.of(character(Breed.IOP, 1), GEAR).maxPods()).isEqualTo(1000 + 10 * 5 + 50);
    }

    @Test
    void malusesNeverBringATotalBelowZero() {
        Stats curse = Stats.of(Map.of(Stat.INITIATIVE, -500, Stat.PROSPECTION, -500, Stat.PODS, -5000));
        Characteristics sheet = Characteristics.of(character(Breed.IOP, 1), curse);

        assertThat(sheet.initiative()).isZero();
        assertThat(sheet.prospection()).isZero();
        assertThat(sheet.maxPods()).isZero();
    }

    @Test
    void theTotalAddsTheGearToTheBase() {
        Characteristics sheet = Characteristics.of(character(Breed.IOP, 1), GEAR);

        assertThat(sheet.total(Stat.STRENGTH)).isEqualTo(10);
        assertThat(sheet.total(Stat.ACTION_POINTS)).isEqualTo(6);
        assertThat(sheet.equipment()).isEqualTo(GEAR);
    }
}
