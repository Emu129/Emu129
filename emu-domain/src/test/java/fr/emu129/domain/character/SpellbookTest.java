package fr.emu129.domain.character;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;

class SpellbookTest {

    private static final SpellTemplate PRESSION = spell(141, 1);
    private static final SpellTemplate BOND = spell(142, 1);
    private static final SpellTemplate CONCENTRATION = spell(144, 3);
    private static final SpellTemplate EPEE = spell(145, 6);
    private static final BreedProgression IOP = new BreedProgression(List.of(BOND, PRESSION, CONCENTRATION, EPEE),
            BoostCosts.DEFAULT);

    private static SpellTemplate spell(int id, int learnedAt) {
        return new SpellTemplate(id, "Sort " + id, List.of(learnedAt, learnedAt, learnedAt, learnedAt, learnedAt,
                learnedAt + 100));
    }

    @Test
    void learnsTheSpellsOfItsLevelInTheFirstFreeCells() {
        Spellbook.Learning learning = Spellbook.EMPTY.learnAvailable(IOP, new Level(3));
        assertThat(learning.learned()).containsExactly(BOND, PRESSION, CONCENTRATION);
        assertThat(learning.spellbook().slots()).containsExactly(new SpellSlot(142, 1, 1), new SpellSlot(141, 1, 2),
                new SpellSlot(144, 1, 3));

        Spellbook moved = learning.spellbook().moveTo(142, 5).orElseThrow();
        Spellbook.Learning later = moved.learnAvailable(IOP, new Level(6));
        assertThat(later.learned()).containsExactly(EPEE);
        assertThat(later.spellbook().find(145)).contains(new SpellSlot(145, 1, 1));
        assertThat(later.spellbook().learnAvailable(IOP, new Level(6)).learned()).isEmpty();
    }

    @Test
    void automaticRanksFollowTheLevelOfTheCharacter() {
        SpellTemplate shot = new SpellTemplate(201, "Tir", List.of(1, 50, 100));
        SpellTemplate quiver = new SpellTemplate(200, "Carquois", List.of(1, 50, 100), true);
        BreedProgression season = new BreedProgression(List.of(quiver, shot), BoostCosts.DEFAULT, true);

        Spellbook first = Spellbook.EMPTY.learnAvailable(season, new Level(49)).spellbook();
        assertThat(first.slots()).as("a passive spell takes no cell")
                .containsExactly(new SpellSlot(200, 1, SpellSlot.NOT_IN_BAR), new SpellSlot(201, 1, 1));

        Spellbook.Learning later = first.learnAvailable(season, new Level(100));
        assertThat(later.learned()).isEmpty();
        assertThat(later.spellbook().slots()).containsExactly(new SpellSlot(200, 3, SpellSlot.NOT_IN_BAR),
                new SpellSlot(201, 3, 1));
        assertThat(later.spellbook().learnAvailable(season, new Level(50)).spellbook().find(201))
                .contains(new SpellSlot(201, 2, 1));
    }

    @Test
    void boostingCostsTheCurrentLevelInPoints() {
        Spellbook book = Spellbook.EMPTY.learnAvailable(IOP, new Level(1)).spellbook();
        Spellbook.SpellBoost boost = book.boost(PRESSION, new Level(10), 1);
        assertThat(boost).isInstanceOf(Spellbook.SpellBoost.Boosted.class);
        Spellbook.SpellBoost.Boosted boosted = (Spellbook.SpellBoost.Boosted) boost;
        assertThat(boosted.cost()).isEqualTo(1);
        assertThat(boosted.slot()).isEqualTo(new SpellSlot(141, 2, 2));

        assertThat(boosted.spellbook().boost(PRESSION, new Level(10), 1))
                .isEqualTo(new Spellbook.SpellBoost.Refused(Spellbook.SpellBoost.Reason.NOT_ENOUGH_POINTS));
        assertThat(book.boost(CONCENTRATION, new Level(10), 5))
                .isEqualTo(new Spellbook.SpellBoost.Refused(Spellbook.SpellBoost.Reason.UNKNOWN_SPELL));
    }

    @Test
    void theLastLevelNeedsAHigherCharacter() {
        Spellbook book = new Spellbook(List.of(new SpellSlot(141, 5, 1)));
        assertThat(book.boost(PRESSION, new Level(100), 5))
                .isEqualTo(new Spellbook.SpellBoost.Refused(Spellbook.SpellBoost.Reason.LEVEL_TOO_LOW));
        assertThat(book.boost(PRESSION, new Level(101), 5)).isInstanceOf(Spellbook.SpellBoost.Boosted.class);
        assertThat(new Spellbook(List.of(new SpellSlot(141, 6, 1))).boost(PRESSION, new Level(200), 99))
                .isEqualTo(new Spellbook.SpellBoost.Refused(Spellbook.SpellBoost.Reason.MAX_LEVEL));
    }

    @Test
    void resetBringsSpellsBackToLevelOneAndForgetsTheTooHighOnes() {
        Spellbook book = new Spellbook(List.of(new SpellSlot(141, 4, 7), new SpellSlot(142, 2, 1),
                new SpellSlot(145, 3, 2), new SpellSlot(999, 3, 3)));
        assertThat(book.resetFor(IOP, new Level(3)).slots()).containsExactly(new SpellSlot(141, 1, 7),
                new SpellSlot(142, 1, 1), new SpellSlot(999, 3, 3));
    }

    @Test
    void anotherClassBringsItsSpellsAndKeepsTheSharedOnes() {
        BreedProgression cra = new BreedProgression(List.of(
                new SpellTemplate(161, "Flèche magique", List.of(1, 1, 1, 1, 1, 101)),
                new SpellTemplate(162, "Oeil de taupe", List.of(9, 9, 9, 9, 9, 109))), BoostCosts.DEFAULT);
        Spellbook book = new Spellbook(List.of(new SpellSlot(141, 5, 1), new SpellSlot(1908, 2, 3),
                new SpellSlot(999, 4, 2)));

        assertThat(book.changingBreed(Breed.IOP, IOP, Breed.CRA, cra, new Level(8)).slots()).containsExactly(
                new SpellSlot(1909, 2, 3), new SpellSlot(999, 4, 2), new SpellSlot(161, 1, 1));
        Spellbook both = new Spellbook(List.of(new SpellSlot(1908, 1, 1), new SpellSlot(1909, 1, 2)));
        assertThat(both.changingBreed(Breed.IOP, IOP, Breed.CRA, cra, new Level(1)).find(1909)).isPresent();
    }

    @Test
    void movingIntoAnOccupiedCellTakesTheOtherSpellOutOfTheBar() {
        Spellbook book = new Spellbook(List.of(new SpellSlot(141, 1, 1), new SpellSlot(142, 1, 2)));
        assertThat(book.moveTo(141, 2).orElseThrow().slots()).containsExactly(new SpellSlot(141, 1, 2),
                new SpellSlot(142, 1, SpellSlot.NOT_IN_BAR));
        assertThat(book.moveTo(141, 28)).as("last cell of the second tab").isPresent();
        assertThat(book.moveTo(141, 29)).isEmpty();
        assertThat(book.moveTo(777, 3)).isEmpty();
        assertThat(book.byPosition()).extracting(SpellSlot::spellId).containsExactly(141, 142);
    }

    @Test
    void clearingACellTakesItsSpellOutOfTheBarAndKeepsItKnown() {
        Spellbook book = new Spellbook(List.of(new SpellSlot(141, 3, 1), new SpellSlot(142, 1, 28),
                new SpellSlot(143, 1, SpellSlot.NOT_IN_BAR)));
        assertThat(book.clearPosition(1).orElseThrow().slots()).containsExactly(
                new SpellSlot(141, 3, SpellSlot.NOT_IN_BAR), new SpellSlot(142, 1, 28),
                new SpellSlot(143, 1, SpellSlot.NOT_IN_BAR));
        assertThat(book.clearPosition(28)).as("last cell of the second tab").isPresent();
        assertThat(book.clearPosition(2)).as("empty cell").isEmpty();
        assertThat(book.clearPosition(SpellSlot.NOT_IN_BAR)).as("not a cell").isEmpty();
        assertThat(book.clearPosition(-1)).isEmpty();
    }

    @Test
    void aBarCellHoldsOneSpell() {
        assertThatThrownBy(() -> new Spellbook(List.of(new SpellSlot(141, 1, 1), new SpellSlot(142, 1, 1))))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aForgottenSpellStaysKnownAtItsFirstLevel() {
        Spellbook book = new Spellbook(List.of(new SpellSlot(141, 5, 7), new SpellSlot(142, 1, 1)));
        assertThat(book.forget(141).orElseThrow().slots()).containsExactly(new SpellSlot(141, 1, 7),
                new SpellSlot(142, 1, 1));
        assertThat(book.forget(142)).as("nothing to forget").isEmpty();
        assertThat(book.forget(143)).as("unknown").isEmpty();
    }
}
