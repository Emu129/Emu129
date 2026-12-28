package fr.emu129.domain.item;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.alignment.Allegiance;
import fr.emu129.domain.alignment.AllegianceView;
import fr.emu129.domain.character.Stat;
import fr.emu129.domain.character.Stats;

/** Chaque opérateur des conditions, aux bornes, et ce qu'on sait dire d'une expression. */
class ItemConditionsOperatorsTest {

    private static final Stats STATS = Stats.of(Map.of(Stat.STRENGTH, 30, Stat.INTELLIGENCE, 31, Stat.AGILITY, 32,
            Stat.WISDOM, 33, Stat.CHANCE, 34, Stat.VITALITY, 35, Stat.MOVEMENT_POINTS, 3, Stat.ACTION_POINTS, 6));
    /** Niveau 60, 5000 kamas, possède 2177, quête 166 en cours, objectif 300 rempli, quête 20 finie, sort 141, 3 âmes 31. */
    private static final ConditionSubject SUBJECT = new ConditionSubject(60, 9, 1, 5000, "Silaisie", STATS, STATS,
            Set.of(2177), Set.of(166), Set.of(300), Set.of(20), Set.of(141), Map.of(31, 3),
            AllegianceView.of(Allegiance.NEUTRAL));

    private static boolean met(String expression) {
        return ItemConditions.parse(expression).isMetBy(SUBJECT);
    }

    @Test
    void numbersAreComparedStrictly() {
        assertThat(met("PL>59")).isTrue();
        assertThat(met("PL>60")).isFalse();
        assertThat(met("PL<61")).isTrue();
        assertThat(met("PL<60")).isFalse();
        assertThat(met("PL=60")).isTrue();
        assertThat(met("PL=61")).isFalse();
        assertThat(met("PL~60")).isTrue();
        assertThat(met("PL!60")).isFalse();
        assertThat(met("PL!61")).isTrue();
        assertThat(met("PK>4999")).isTrue();
        assertThat(met("PK>5000")).isFalse();
        assertThat(met("PG=9")).isTrue();
        assertThat(met("PS=1")).isTrue();
    }

    @Test
    void aValueThatIsNotANumberNeverForbids() {
        assertThat(met("PL>beaucoup")).isTrue();
        assertThat(met("POXabc")).isTrue();
        assertThat(met("Qa=abc")).isTrue();
        assertThat(met("SC=abc")).isTrue();
        assertThat(met("PJ=abc")).isTrue();
    }

    @Test
    void namesAreComparedExactlyOrWithoutCase() {
        assertThat(met("PN=Silaisie")).isTrue();
        assertThat(met("PN=silaisie")).isFalse();
        assertThat(met("PN!silaisie")).isTrue();
        assertThat(met("PN!Silaisie")).isFalse();
        assertThat(met("PN~SILAISIE")).isTrue();
        assertThat(met("PN~Autre")).isFalse();
        assertThat(met("PN>Autre")).isTrue();
    }

    @Test
    void ownedItemsQuestsObjectivesAndSpellsAreLookedUpByIdentifier() {
        assertThat(met("PO=2177")).isTrue();
        assertThat(met("PO=2178")).isFalse();
        assertThat(met("PO!2178")).isTrue();
        assertThat(met("PO>2178")).isTrue();
        assertThat(met("Qa=166")).isTrue();
        assertThat(met("Qa=167")).isFalse();
        assertThat(met("Qa!166")).isFalse();
        assertThat(met("Qa!167")).isTrue();
        assertThat(met("Qa>167")).isTrue();
        assertThat(met("Qo=300")).isTrue();
        assertThat(met("Qo=301")).isFalse();
        assertThat(met("Qf=20")).isTrue();
        assertThat(met("Qf=21")).isFalse();
        assertThat(met("SK=141")).isTrue();
        assertThat(met("SK!141")).isFalse();
    }

    @Test
    void soulsAreCountedBySpecies() {
        assertThat(met("SC=31")).isTrue();
        assertThat(met("SC=31,3")).isTrue();
        assertThat(met("SC=31,4")).isFalse();
        assertThat(met("SC!31,4")).isTrue();
        assertThat(met("SC!31,3")).isFalse();
        assertThat(met("SC=32")).isFalse();
        assertThat(met("SC=31,beaucoup")).isTrue();
    }

    @Test
    void eachCharacteristicLetterReadsItsOwnCharacteristic() {
        assertThat(met("CS=30&CI=31&CA=32&CW=33&CC=34&CV=35&CM=3&CP=6")).isTrue();
        assertThat(met("Cs=30&Ci=31&Ca=32&Cw=33&Cc=34&Cv=35")).isTrue();
        for (String wrong : new String[] {"CS=31", "CI=30", "CA=31", "CW=32", "CC=33", "CV=34", "CM=4", "CP=7"}) {
            assertThat(met(wrong)).as(wrong).isFalse();
        }
        assertThat(met("CX=999")).as("unknown characteristic").isTrue();
        assertThat(met("ZZ=999")).as("unknown criterion").isTrue();
    }

    @Test
    void aSubjectWithoutJobNorFeatReachesNoLevel() {
        assertThat(met("PJ=2")).isFalse();
        assertThat(met("PJ!2")).isTrue();
        assertThat(met("PJ>2,0")).isFalse();
        assertThat(met("PJ<2,1")).isTrue();
        assertThat(met("PJ<2,0")).isFalse();
        assertThat(met("PJ~2")).isTrue();
        assertThat(met("Pj=2")).isFalse();
        assertThat(met("Pg=5")).isFalse();
        assertThat(met("PR=0")).isTrue();
        assertThat(met("PR=1")).isFalse();
        assertThat(met("PX=1")).isFalse();
    }

    @Test
    void anExpressionKnowsWhetherItIsEmptyAndWhichCriteriaNobodyChecks() {
        assertThat(ItemConditions.NONE.isEmpty()).isTrue();
        assertThat(ItemConditions.parse("PL>59").isEmpty()).isFalse();
        assertThat(ItemConditions.NONE.unknownCriteria()).isEmpty();
        assertThat(ItemConditions.parse("PL>59&(CS>10|PZ=1)").unknownCriteria()).isEmpty();
        assertThat(ItemConditions.parse("PL>59&(ZZ>10|PZ=1)&YY=2|XX=3").unknownCriteria())
                .containsExactlyInAnyOrder("ZZ", "YY", "XX");
    }

    @Test
    void twoExpressionsAreEqualWhenTheirTextIs() {
        ItemConditions conditions = ItemConditions.parse(" PL>59 ");

        assertThat(conditions).isEqualTo(ItemConditions.parse("PL>59")).hasSameHashCodeAs(ItemConditions.parse("PL>59"));
        assertThat(conditions).isNotEqualTo(ItemConditions.parse("PL>58")).isNotEqualTo("PL>59");
        assertThat(conditions.hashCode()).isEqualTo("PL>59".hashCode());
        assertThat(conditions).hasToString("ItemConditions[PL>59]");
    }

    @Test
    void aBrokenExpressionIsRefused() {
        assertThatThrownBy(() -> ItemConditions.parse("PL>59)")).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("')'");
        assertThatThrownBy(() -> ItemConditions.parse("(PL>59")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ItemConditions.parse("PL>59&")).isInstanceOf(IllegalArgumentException.class);
    }
}
