package fr.emu129.domain.item;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.alignment.Allegiance;
import fr.emu129.domain.alignment.AllegianceView;
import fr.emu129.domain.character.Stat;
import fr.emu129.domain.character.Stats;

class ItemConditionsTest {

    private static final int CRA = 9;
    private static final int OSAMODAS = 2;
    private static final int XELOR = 5;

    private static ConditionSubject subject(int breedId, Map<Stat, Integer> base, Map<Stat, Integer> equipment) {
        Stats baseStats = Stats.of(base);
        return new ConditionSubject(60, breedId, 1, 5000, "Silaisie", baseStats, baseStats.plus(Stats.of(equipment)),
                Set.of(2177));
    }

    @Test
    void noConditionsAreAlwaysMet() {
        assertThat(ItemConditions.parse("  ")).isSameAs(ItemConditions.NONE);
        assertThat(ItemConditions.NONE.isMetBy(subject(CRA, Map.of(), Map.of()))).isTrue();
    }

    @Test
    void severalCopiesOfAnItemMayBeNeeded() {
        Stats none = Stats.of(Map.of());
        ConditionSubject rich = new ConditionSubject(60, CRA, 1, 0, "Silaisie", none, none, Map.of(20505, 2000), Set.of(),
                Set.of(), Set.of(), Set.of(), Map.of(), Set.of(), AllegianceView.of(Allegiance.NEUTRAL), CivilStatus.NONE);

        assertThat(ItemConditions.parse("PO=20505,2000").isMetBy(rich)).isTrue();
        assertThat(ItemConditions.parse("PO=20505,2001").isMetBy(rich)).isFalse();
        assertThat(ItemConditions.parse("PO!20505,2001").isMetBy(rich)).isTrue();
        assertThat(ItemConditions.parse("PO=20505").isMetBy(rich)).isTrue();
    }

    @Test
    void uppercaseCharacteristicsCountTheEquipmentAndLowercaseOnlyTheBase() {
        ItemConditions total = ItemConditions.parse("CS>30");
        ItemConditions base = ItemConditions.parse("Cs<25");

        ConditionSubject strong = subject(CRA, Map.of(Stat.STRENGTH, 20), Map.of(Stat.STRENGTH, 11));
        assertThat(total.isMetBy(strong)).isTrue();
        assertThat(base.isMetBy(strong)).isTrue();
        assertThat(total.isMetBy(subject(CRA, Map.of(Stat.STRENGTH, 20), Map.of(Stat.STRENGTH, 10)))).isFalse();
        assertThat(base.isMetBy(subject(CRA, Map.of(Stat.STRENGTH, 25), Map.of()))).isFalse();
    }

    @Test
    void andBindsTighterThanOrAndParenthesesGroup() {
        ItemConditions hammer = ItemConditions.parse("CI>150&CV>150&(PG=2|PG=5)");
        Map<Stat, Integer> stats = Map.of(Stat.INTELLIGENCE, 151, Stat.VITALITY, 151);

        assertThat(hammer.isMetBy(subject(OSAMODAS, stats, Map.of()))).isTrue();
        assertThat(hammer.isMetBy(subject(XELOR, stats, Map.of()))).isTrue();
        assertThat(hammer.isMetBy(subject(CRA, stats, Map.of()))).isFalse();
        assertThat(hammer.isMetBy(subject(XELOR, Map.of(Stat.INTELLIGENCE, 151), Map.of()))).isFalse();

        ItemConditions either = ItemConditions.parse("PG=9&CA>250|PG=5");
        assertThat(either.isMetBy(subject(XELOR, Map.of(), Map.of()))).isTrue();
        assertThat(either.isMetBy(subject(CRA, Map.of(), Map.of()))).isFalse();
    }

    @Test
    void readsLevelGenderKamasNameAndOwnedItems() {
        ConditionSubject subject = subject(CRA, Map.of(), Map.of());

        assertThat(ItemConditions.parse("PL>59").isMetBy(subject)).isTrue();
        assertThat(ItemConditions.parse("PL<16").isMetBy(subject)).isFalse();
        assertThat(ItemConditions.parse("PS=0").isMetBy(subject)).isFalse();
        assertThat(ItemConditions.parse("PK>790000").isMetBy(subject)).isFalse();
        assertThat(ItemConditions.parse("PN~silaisie").isMetBy(subject)).isTrue();
        assertThat(ItemConditions.parse("PO=2177").isMetBy(subject)).isTrue();
        assertThat(ItemConditions.parse("PO!2177").isMetBy(subject)).isFalse();
    }

    @Test
    void brokenItemsCanNeverBeWornAndInapplicableCriteriaAreMet() {
        ConditionSubject subject = subject(CRA, Map.of(), Map.of());

        assertThat(ItemConditions.parse("BI=non équipable").isMetBy(subject)).isFalse();
        assertThat(ItemConditions.parse("PZ=1&SI=1001&MK<10164,30").isMetBy(subject)).isTrue();
        assertThat(ItemConditions.parse("POX10055&POX10054").isMetBy(subject)).isTrue();
        assertThat(ItemConditions.parse("PL>59\r\n").expression()).isEqualTo("PL>59");
    }

    @Test
    void alignmentCriteriaLookAtTheAllegiance() {
        Allegiance knight = new Allegiance(Alignment.BONTA, 45, 1600, 0, true, 3);
        ConditionSubject neutral = subject(CRA, Map.of(), Map.of());
        ConditionSubject bontarian = aligned(new AllegianceView(knight, 5, Alignment.BRAKMAR));
        ConditionSubject folded = aligned(AllegianceView.of(knight.hidingWings()));

        assertThat(ItemConditions.parse("Ps=1&Pa>20").isMetBy(neutral)).isFalse();
        assertThat(ItemConditions.parse("Ps=1&Pa>20").isMetBy(bontarian)).isTrue();
        assertThat(ItemConditions.parse("Ps=2").isMetBy(bontarian)).isFalse();
        assertThat(ItemConditions.parse("PP>2").isMetBy(bontarian)).isTrue();
        assertThat(ItemConditions.parse("PP>2").isMetBy(folded)).as("folded wings").isFalse();
        assertThat(ItemConditions.parse("AG=3").isMetBy(folded)).as("the clerk knows the grade").isTrue();
        assertThat(ItemConditions.parse("AD<14&AM=2").isMetBy(bontarian)).isTrue();
        assertThat(ItemConditions.parse("AD<14").isMetBy(folded)).isFalse();
    }

    private static ConditionSubject aligned(AllegianceView allegiance) {
        Stats none = Stats.of(Map.of());
        return new ConditionSubject(60, CRA, 1, 0, "Silaisie", none, none, Set.of(), Set.of(), Set.of(),
                Set.of(), Set.of(), Map.of(), allegiance);
    }

    @Test
    void questCriteriaLookAtTheQuestsInProgress() {
        Stats none = Stats.of(Map.of());
        ConditionSubject onQuest = new ConditionSubject(60, CRA, 1, 0, "Silaisie", none, none, Set.of(), Set.of(166));
        ConditionSubject idle = subject(CRA, Map.of(), Map.of());

        assertThat(ItemConditions.parse("Qa=166").isMetBy(onQuest)).isTrue();
        assertThat(ItemConditions.parse("Qa=166").isMetBy(idle)).isFalse();
        assertThat(ItemConditions.parse("Qa!166").isMetBy(idle)).isTrue();
        assertThat(ItemConditions.parse("Qa=439").isMetBy(onQuest)).isFalse();
    }

    @Test
    void dialogsLookAtTheObjectivesAlreadyFulfilled() {
        Stats none = Stats.of(Map.of());
        ConditionSubject halfway = new ConditionSubject(60, CRA, 1, 0, "Silaisie", none, none, Set.of(), Set.of(112),
                Set.of(2950), Set.of(), Set.of(), Map.of(), AllegianceView.of(Allegiance.NEUTRAL));

        assertThat(ItemConditions.parse("Qo=2950").isMetBy(halfway)).isTrue();
        assertThat(ItemConditions.parse("Qo=2950&Qo=2951").isMetBy(halfway)).isFalse();
        assertThat(ItemConditions.parse("Qo!2951").isMetBy(halfway)).isTrue();
    }

    @Test
    void dialogsLookAtFinishedQuestsKnownSpellsAndCarriedSouls() {
        Stats none = Stats.of(Map.of());
        ConditionSubject hunter = new ConditionSubject(60, CRA, 1, 0, "Silaisie", none, none, Set.of(), Set.of(445),
                Set.of(), Set.of(440), Set.of(413), Map.of(153, 3, 119, 1), AllegianceView.of(Allegiance.NEUTRAL));

        assertThat(ItemConditions.parse("Qf=440&SK=413").isMetBy(hunter)).isTrue();
        assertThat(ItemConditions.parse("Qf=445").isMetBy(hunter)).as("still in progress").isFalse();
        assertThat(ItemConditions.parse("Qf!439&SK!414").isMetBy(hunter)).isTrue();
        assertThat(ItemConditions.parse("SC=119").isMetBy(hunter)).isTrue();
        assertThat(ItemConditions.parse("Qa=445&(SC=153,3|Qo=2675)").isMetBy(hunter)).isTrue();
        assertThat(ItemConditions.parse("SC=119,2").isMetBy(hunter)).as("one soul is missing").isFalse();
        assertThat(ItemConditions.parse("SC!118").isMetBy(hunter)).isTrue();
    }

    @Test
    void dialogsLookAtTheOrderAndItsRank() {
        Allegiance recruit = Allegiance.joining(Alignment.BONTA);
        ConditionSubject squire = aligned(AllegianceView.of(recruit.specializing(3)));

        assertThat(ItemConditions.parse("AO=2&AR=2").isMetBy(squire)).isTrue();
        assertThat(ItemConditions.parse("AO=0").isMetBy(squire)).isFalse();
        assertThat(ItemConditions.parse("AO=0&AR=0").isMetBy(aligned(AllegianceView.of(recruit)))).isTrue();
    }

    @Test
    void jobCriteriaLookAtTheLevelsAndTheToolInHand() {
        ConditionSubject miner = citizen(new CivilStatus(Map.of(24, 21, 2, 20), OptionalInt.of(24), false, false));

        assertThat(ItemConditions.parse("PJ=24&PJ=2").isMetBy(miner)).isTrue();
        assertThat(ItemConditions.parse("PJ=43").isMetBy(miner)).isFalse();
        assertThat(ItemConditions.parse("PJ>2,20").isMetBy(miner)).as("level 20 is not above 20").isFalse();
        assertThat(ItemConditions.parse("PJ>2,20|PJ>24,20").isMetBy(miner)).isTrue();
        assertThat(ItemConditions.parse("Pj=24").isMetBy(miner)).isTrue();
        assertThat(ItemConditions.parse("Pj=2").isMetBy(miner)).as("the axe is in the bag").isFalse();
    }

    @Test
    void weddingAndStaffCriteriaLookAtTheCivilStatus() {
        ConditionSubject single = citizen(CivilStatus.NONE);
        ConditionSubject marriedStaff = citizen(new CivilStatus(Map.of(), OptionalInt.empty(), true, true));

        assertThat(ItemConditions.parse("PR=0").isMetBy(single)).isTrue();
        assertThat(ItemConditions.parse("PR=0").isMetBy(marriedStaff)).isFalse();
        assertThat(ItemConditions.parse("(PX=3)|(PX=4)").isMetBy(single)).isFalse();
        assertThat(ItemConditions.parse("(PX=3)|(PX=4)").isMetBy(marriedStaff)).isTrue();
    }

    @Test
    void aSturdyNetIsForThoseWithoutAMount() {
        ItemConditions net = ItemConditions.parse("Pq=0");
        CivilStatus rider = new CivilStatus(Map.of(), OptionalInt.empty(), false, false, OptionalInt.empty(), true);

        assertThat(net.unknownCriteria()).isEmpty();
        assertThat(net.isMetBy(citizen(CivilStatus.NONE))).isTrue();
        assertThat(net.isMetBy(citizen(rider))).isFalse();
    }

    @Test
    void someItemsWorkInAFewPlacesOnly() {
        CivilStatus lost = CivilStatus.NONE;
        CivilStatus inTheForest = new CivilStatus(Map.of(), OptionalInt.empty(), false, false, OptionalInt.of(22));
        ItemConditions acorn = ItemConditions.parse("Sc=2&(PB=4|PB=22|PB=33)");

        assertThat(acorn.unknownCriteria()).isEmpty();
        assertThat(acorn.isMetBy(citizen(inTheForest))).isTrue();
        assertThat(acorn.isMetBy(citizen(lost))).isFalse();
    }

    private static ConditionSubject citizen(CivilStatus status) {
        Stats none = Stats.of(Map.of());
        return new ConditionSubject(60, CRA, 1, 0, "Silaisie", none, none, Map.of(), Set.of(), Set.of(),
                Set.of(), Set.of(), Map.of(), Set.of(), AllegianceView.of(Allegiance.NEUTRAL), status);
    }

    @Test
    void malformedExpressionsAreRejected() {
        assertThatThrownBy(() -> ItemConditions.parse("CS>4&")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ItemConditions.parse("(CS>4")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ItemConditions.parse("CS>4)")).isInstanceOf(IllegalArgumentException.class);
    }
}
