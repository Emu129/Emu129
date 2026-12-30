package fr.emu129.temporis.parchomancy;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.npc.AnswerAction;

/** EMU129-393 : Mord compte les sorts, Serafix Flekse les niveaux, Halvari Sendor ceux des métiers. */
class TieredQuestTest {

    private static final CharacterId ANNA = new CharacterId(1);

    private final Climber anna = new Climber();

    private static TieredQuest of(TieredQuest.Measure measure) {
        return TieredQuest.readAll().stream().filter(quest -> quest.measure() == measure).findFirst().orElseThrow();
    }

    private void evaluate(TieredQuest.Measure measure, int value) {
        ((AnswerAction.Custom) of(measure).evaluate(anna, player -> value)).effect().accept(ANNA);
    }

    @Test
    void theFirstLookAtTheSpellbookStartsTheQuest() {
        evaluate(TieredQuest.Measure.MASTERY, 9);

        assertThat(anna.started).containsExactly(20503);
        assertThat(anna.completed).isEmpty();
        assertThat(anna.told).containsExactly(
                "Sorts de Parchomancie maîtrisés : 9. Mord vous attend quand vous en maîtriserez 10.");
    }

    @Test
    void everyReachedTierIsValidated() {
        evaluate(TieredQuest.Measure.MASTERY, 61);

        assertThat(anna.completed).containsExactly(205021, 205022, 205023, 205024);
        assertThat(anna.told).singleElement().asString().endsWith("quand vous en maîtriserez 80.");
    }

    @Test
    void theLastTierEndsTheQuest() {
        evaluate(TieredQuest.Measure.ROUTINE, 200);

        assertThat(anna.completed).hasSize(10);
        assertThat(anna.told).singleElement().asString().endsWith("n'a plus de place dans son carnet.");
    }

    @Test
    void eachQuestHasItsOwnStepsAndGrowingRewards() {
        assertThat(TieredQuest.readAll()).hasSize(3).allSatisfy(quest -> assertThat(quest.tiers())
                .isSortedAccordingTo((left, right) -> Integer.compare(left.tokens(), right.tokens()))
                .extracting(TieredQuest.Tier::threshold).isSorted());
        assertThat(TieredQuest.readAll().stream().flatMap(quest -> quest.tiers().stream()).map(TieredQuest.Tier::step))
                .doesNotHaveDuplicates();
        assertThat(Stream.of(TieredQuest.Measure.values()).map(TieredQuest.Measure::quest))
                .containsExactly(20503, 20505, 20506);
    }
}
