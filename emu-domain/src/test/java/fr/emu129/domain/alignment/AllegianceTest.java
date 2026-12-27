package fr.emu129.domain.alignment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.alignment.Specialization.Order;

class AllegianceTest {

    private static final Allegiance BONTARIAN = Allegiance.joining(Alignment.BONTA);

    @Test
    void aRecruitStartsFromScratchWithHisWingsShown() {
        assertThat(BONTARIAN).isEqualTo(new Allegiance(Alignment.BONTA, 1, 0, 0, true, 1));
        assertThat(Allegiance.joining(Alignment.BRAKMAR).specialization()).isEqualTo(18);
        assertThat(BONTARIAN.grade()).isEqualTo(1);
        assertThat(Allegiance.joining(Alignment.NEUTRAL)).isEqualTo(Allegiance.NEUTRAL);
        assertThat(Allegiance.NEUTRAL.grade()).isZero();
    }

    @Test
    void honourMakesTheGradeAndStaysWithinItsBounds() {
        assertThat(BONTARIAN.gainingHonour(499).grade()).isEqualTo(1);
        assertThat(BONTARIAN.gainingHonour(500).grade()).isEqualTo(2);
        assertThat(BONTARIAN.gainingHonour(17500).grade()).isEqualTo(10);
        assertThat(BONTARIAN.gainingHonour(99999).honour()).isEqualTo(18000);
        assertThat(BONTARIAN.gainingHonour(100).gainingHonour(-300).honour()).isZero();
        assertThat(BONTARIAN.gainingDisgrace(-1)).isEqualTo(BONTARIAN);
    }

    @Test
    void foldingTheWingsHidesTheGradeAndCostsFivePercentOfTheHonour() {
        Allegiance folded = BONTARIAN.gainingHonour(1600).hidingWings();

        assertThat(folded.honour()).isEqualTo(1520);
        assertThat(folded.grade()).isEqualTo(3);
        assertThat(folded.shownGrade()).isZero();
        assertThat(folded.hidingWings()).as("already folded").isEqualTo(folded);
        assertThat(folded.showingWings().shownGrade()).isEqualTo(3);
    }

    @Test
    void aNeutralHasNeitherHonourNorWings() {
        assertThat(Allegiance.NEUTRAL.gainingHonour(100).gainingDisgrace(1).showingWings().reachingLevel(5)
                .specializing(2)).isEqualTo(Allegiance.NEUTRAL);
    }

    @Test
    void theAlignmentLevelOnlyRises() {
        assertThat(BONTARIAN.reachingLevel(12).reachingLevel(4).level()).isEqualTo(12);
        assertThat(BONTARIAN.reachingLevel(300).level()).isEqualTo(Allegiance.MAX_LEVEL);
        assertThatThrownBy(() -> new Allegiance(Alignment.BONTA, 101, 0, 0, true, 1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void theAlignmentChannelNeedsTheThirdGradeOrAnOrderAndNoDisgrace() {
        assertThat(BONTARIAN.mayUseAlignmentChannel()).isFalse();
        assertThat(BONTARIAN.gainingHonour(1500).mayUseAlignmentChannel()).isTrue();
        assertThat(BONTARIAN.gainingHonour(1600).hidingWings().mayUseAlignmentChannel()).isFalse();
        assertThat(BONTARIAN.specializing(Order.SAVING_SPIRIT.idOfRank(1)).mayUseAlignmentChannel()).isTrue();
        assertThat(BONTARIAN.gainingHonour(1500).gainingDisgrace(1).mayUseAlignmentChannel()).isFalse();
    }

    @Test
    void whoAttacksAndHelpsWhomFollowsTheClient() {
        assertThat(Alignment.NEUTRAL.canAttack(Alignment.BONTA)).isFalse();
        assertThat(Alignment.BONTA.canAttack(Alignment.BONTA)).isFalse();
        assertThat(Alignment.BONTA.canAttack(Alignment.BRAKMAR)).isTrue();
        assertThat(Alignment.BRAKMAR.canAttack(Alignment.NEUTRAL)).isTrue();
        assertThat(Alignment.MERCENARY.canAttack(Alignment.MERCENARY)).isTrue();
        assertThat(Alignment.BONTA.canHelp(Alignment.BRAKMAR)).isFalse();
        assertThat(Alignment.NEUTRAL.canHelp(Alignment.NEUTRAL)).isTrue();
        assertThat(Alignment.NEUTRAL.canHelp(Alignment.MERCENARY)).isFalse();
        assertThat(Alignment.BONTA.canHelp(Alignment.MERCENARY)).isTrue();
    }

    @Test
    void sanctionsComeOneAfterAnother() {
        Allegiance disgraced = BONTARIAN.gainingDisgrace(2);

        assertThat(Sanction.BANK.appliesTo(disgraced)).isTrue();
        assertThat(Sanction.ZAAPI.appliesTo(disgraced)).isTrue();
        assertThat(Sanction.ZAAP.appliesTo(disgraced)).isFalse();
        assertThat(Sanction.BANK.appliesTo(BONTARIAN)).isFalse();
    }

    @Test
    void theRankInAnOrderIsTheLevelOfItsFeats() {
        Specialization knight = Specialization.of(Order.VALIANT_HEART.idOfRank(3));

        assertThat(knight.order()).contains(Order.VALIANT_HEART);
        assertThat(knight.featLevel(Feat.WEAKENING)).isEqualTo(3);
        assertThat(knight.featLevel(Feat.CAMOUFLAGE)).isZero();
        assertThat(knight.requiredLevel()).isEqualTo(60);
        assertThat(Specialization.of(1).order()).isEmpty();
        assertThat(Specialization.of(1).featLevel(Feat.WEAKENING)).isZero();
        for (Order order : Order.values()) {
            assertThat(Specialization.of(order.idOfRank(1)).order()).contains(order);
            assertThat(Specialization.of(order.idOfRank(Specialization.RANKS)).order()).contains(order);
        }
    }
}
