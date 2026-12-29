package fr.emu129.temporis.parchomancy;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.npc.AnswerAction;

/** EMU129-385 : Mord compte les sorts, palier après palier. */
class SpellMasteryTest {

    private static final CharacterId ANNA = new CharacterId(1);

    private final Climber anna = new Climber();
    private final SpellMastery mastery = SpellMastery.read();

    private void evaluate(int spells) {
        ((AnswerAction.Custom) mastery.evaluate(anna, player -> spells)).effect().accept(ANNA);
    }

    @Test
    void theFirstLookAtTheSpellbookStartsTheQuest() {
        evaluate(19);

        assertThat(anna.started).containsExactly(SpellMastery.QUEST);
        assertThat(anna.completed).isEmpty();
        assertThat(anna.told).containsExactly(
                "Sorts de Parchomancie maîtrisés : 19. Mord vous attend quand vous en maîtriserez 20.");
    }

    @Test
    void everyReachedTierIsValidated() {
        evaluate(61);

        assertThat(anna.completed).containsExactly(205021, 205022, 205023);
        assertThat(anna.told).singleElement().asString().endsWith("quand vous en maîtriserez 80.");
    }

    @Test
    void theLastTierEndsTheHunt() {
        evaluate(120);

        assertThat(anna.completed).hasSize(6);
        assertThat(anna.told).singleElement().asString().endsWith("Mord n'a plus rien à vous apprendre.");
    }
}
