package fr.emu129.domain.fight;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.monster.MonsterGradeStats.MonsterCharacteristics;
import fr.emu129.domain.monster.Resistances;

class FightFormulasTest {

    private static final FighterStats STRONG = new FighterStats(100, 50, 0, 0, 5, 20, 3, 0, 0, 0, 2, 0, 0, 0, 0, 0);

    @Test
    void damageGrowsWithTheElementStatThePercentAndTheFixedBonus() {
        assertThat(FightFormulas.damage(10, Element.EARTH, STRONG)).isEqualTo(10 * 220 / 100 + 5);
        assertThat(FightFormulas.damage(10, Element.FIRE, STRONG)).isEqualTo(10 * 170 / 100 + 5);
        assertThat(FightFormulas.damage(10, Element.WATER, FighterStats.NONE)).isEqualTo(10);
    }

    @Test
    void monstersHitWithTheirOwnFixedBonuses() {
        FighterStats royalTofu = FighterStats.ofMonster(new MonsterCharacteristics(0, 200, 0, 0, 100, 30, 50, 4));

        assertThat(FightFormulas.damage(10, Element.AIR, royalTofu)).isEqualTo(10 * 250 / 100 + 30);
        assertThat(FightFormulas.heal(10, royalTofu)).isEqualTo(FightFormulas.heal(10, FighterStats.NONE) + 4);
        assertThat(royalTofu.wisdom()).as("experience is for players").isZero();
    }

    @Test
    void resistancesReduceByPercentThenByFixedValue() {
        Resistances halfEarth = new Resistances(0, 50, -20, 0, 0, 0, 0);

        assertThat(FightFormulas.afterResistances(30, Element.EARTH, halfEarth, STRONG)).isEqualTo(15 - 2);
        assertThat(FightFormulas.afterResistances(30, Element.FIRE, halfEarth, STRONG)).as("weakness").isEqualTo(36);
        assertThat(FightFormulas.afterResistances(30, Element.EARTH, new Resistances(0, 150, 0, 0, 0, 0, 0),
                FighterStats.NONE)).isZero();
    }

    @Test
    void healsGrowWithIntelligence() {
        assertThat(FightFormulas.heal(10, STRONG)).isEqualTo(15 + 3);
    }

    @Test
    void agilityAndBonusesMakeCriticalHitsMoreLikely() {
        assertThat(FightFormulas.criticalRate(0, STRONG)).isZero();
        assertThat(FightFormulas.criticalRate(50, FighterStats.NONE)).isEqualTo((int) (50 * 2.9901 / Math.log(12)));
        int agile = FightFormulas.criticalRate(50, FighterStats.ofCharacteristics(0, 0, 0, 200));
        assertThat(agile).isLessThan(FightFormulas.criticalRate(50, FighterStats.NONE)).isGreaterThanOrEqualTo(2);
        assertThat(FightFormulas.criticalRate(3, FighterStats.ofCharacteristics(0, 0, 0, 10000))).isEqualTo(2);
    }

    @Test
    void escapingDependsOnAgilityAndStaysBetweenTenAndNinety() {
        assertThat(FightFormulas.escapeChance(0, List.of(0))).isEqualTo(50);
        assertThat(FightFormulas.escapeChance(0, List.of(500))).isEqualTo(10);
        assertThat(FightFormulas.escapeChance(1000, List.of(0))).isEqualTo(90);
        assertThat(FightFormulas.escapeChance(100, List.of(50, 50))).isEqualTo(300 * 125 / 250 - 100);
    }
}
