package fr.emu129.domain.fight;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.random.RandomGenerator;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.item.Accessories;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.monster.Resistances;

/** Retrait de PA et de PM, coups critiques avec bonus, plafond de résistance des joueurs. */
class PointRemovalTest {

    private static RandomGenerator always(double roll) {
        return new Random() {
            private static final long serialVersionUID = 1L;

            @Override
            public double nextDouble() {
                return roll;
            }
        };
    }

    @Test
    void aTargetWithoutPointsLosesNone() {
        assertThat(FightFormulas.pointsLost(2, 0, 0, 3, 0, always(0.0))).isZero();
        assertThat(FightFormulas.pointsLost(2, 0, 0, 3, -1, always(0.0))).isZero();
    }

    @Test
    void atEqualStrengthAFullTargetLosesItsFirstPointOneTimeInTwo() {
        assertThat(FightFormulas.pointsLost(1, 0, 0, 6, 6, always(0.49))).isEqualTo(1);
        assertThat(FightFormulas.pointsLost(1, 0, 0, 6, 6, always(0.5))).isZero();
    }

    @Test
    void eachPointLostMakesTheNextOneHarderToTake() {
        // 6/6 : 50 %, puis 5/6 : 41,7 %, puis 4/6 : 33,3 %.
        assertThat(FightFormulas.pointsLost(3, 0, 0, 6, 6, always(0.45))).isEqualTo(1);
        assertThat(FightFormulas.pointsLost(3, 0, 0, 6, 6, always(0.40))).isEqualTo(2);
        assertThat(FightFormulas.pointsLost(3, 0, 0, 6, 6, always(0.30))).isEqualTo(3);
    }

    @Test
    void aTargetAlreadyShortOfPointsDodgesMore() {
        // 3 points sur 6 : 25 %.
        assertThat(FightFormulas.pointsLost(1, 0, 0, 3, 6, always(0.24))).isEqualTo(1);
        assertThat(FightFormulas.pointsLost(1, 0, 0, 3, 6, always(0.26))).isZero();
    }

    @Test
    void fourWisdomPointsOfTheCasterAddOneToTheRemoval() {
        // Sagesse 4 : retrait de 2, donc 100 % puis 83,3 % puis 66,7 %.
        assertThat(FightFormulas.pointsLost(3, 4, 0, 6, 6, always(0.99))).isEqualTo(1);
        assertThat(FightFormulas.pointsLost(3, 4, 0, 6, 6, always(0.80))).isEqualTo(2);
        assertThat(FightFormulas.pointsLost(3, 4, 0, 6, 6, always(0.60))).isEqualTo(3);
    }

    @Test
    void eachDodgePointOfTheTargetDividesTheChance() {
        // Esquive 1 : 25 % puis 20,8 %.
        assertThat(FightFormulas.pointsLost(2, 0, 1, 6, 6, always(0.24))).isEqualTo(1);
        assertThat(FightFormulas.pointsLost(2, 0, 1, 6, 6, always(0.20))).isEqualTo(2);
        assertThat(FightFormulas.pointsLost(2, 0, 1, 6, 6, always(0.25))).isZero();
        // Sagesse 8 contre esquive 2 : 3 contre 3, comme à égalité.
        assertThat(FightFormulas.pointsLost(1, 8, 2, 6, 6, always(0.49))).isEqualTo(1);
        assertThat(FightFormulas.pointsLost(1, 8, 2, 6, 6, always(0.5))).isZero();
    }

    @Test
    void negativeWisdomOrDodgeCountsForNothing() {
        assertThat(FightFormulas.pointsLost(1, -8, 0, 6, 6, always(0.49))).isEqualTo(1);
        assertThat(FightFormulas.pointsLost(1, 0, -5, 6, 6, always(0.49))).isEqualTo(1);
        assertThat(FightFormulas.pointsLost(1, 0, -5, 6, 6, always(0.51))).isZero();
    }

    @Test
    void aTargetNeverLosesMorePointsThanItHasNorThanTheSpellTakes() {
        assertThat(FightFormulas.pointsLost(5, 0, 0, 2, 6, always(0.0))).isEqualTo(2);
        assertThat(FightFormulas.pointsLost(2, 0, 0, 6, 6, always(0.0))).isEqualTo(2);
        assertThat(FightFormulas.pointsLost(0, 0, 0, 6, 6, always(0.0))).isZero();
        assertThat(FightFormulas.pointsLost(3, 0, 0, 0, 6, always(0.0))).isZero();
    }

    @Test
    void aCriticalHitBonusLowersTheRateOfTheSpell() {
        FighterStats lucky = new FighterStats(0, 0, 0, 0, 0, 0, 0, 10, 0, 0, 0, 0, 0, 0, 0, 0);

        assertThat(FightFormulas.criticalRate(50, lucky)).isEqualTo((int) (40 * 2.9901 / Math.log(12)));
        assertThat(FightFormulas.criticalRate(5, lucky)).isEqualTo(2);
    }

    @Test
    void aPlayerNeverResistsMoreThanHalfTheDamageButAMonsterMay() {
        Resistances thick = new Resistances(0, 80, 0, 0, 0, 0, 0);
        PlayerCharacter character = new PlayerCharacter(new CharacterId(7), new AccountId(1),
                new CharacterName("Iop"), Breed.IOP, Gender.MALE, new Level(1), new Progress(0, 0, 0),
                Colors.DEFAULT, Kamas.ZERO, new MapPosition(1, 200));
        Fighter player = new Fighter(7, FightTeam.CHALLENGERS, new Combatant.Player(character, Accessories.NONE), 1,
                200, 55, 55, 6, 3, 0, thick, FighterStats.NONE, Map.of(), false, false);
        Fighter monster = new Fighter(-1, FightTeam.DEFENDERS, new Combatant.Monster(
                new MonsterTemplate(31, "Larve Bleue", 1563, "-1,-1,-1", List.of(2)), 1), 2, 10, 10, 10, 4, 2, 0,
                thick, FighterStats.NONE, Map.of(), true, false);

        assertThat(FightFormulas.afterResistances(100, Element.EARTH, player)).isEqualTo(50);
        assertThat(FightFormulas.afterResistances(100, Element.EARTH, monster)).isEqualTo(20);
    }
}
