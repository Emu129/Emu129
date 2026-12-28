package fr.emu129.domain.character;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

/** Apprendre, oublier un niveau et ranger des sorts dans la barre. */
class SpellbookTeachingTest {

    private final Spellbook book = new Spellbook(List.of(new SpellSlot(161, 3, 1), new SpellSlot(169, 1, 3)));

    @Test
    void aKnownSpellChangesLevelAndKeepsItsCell() {
        assertThat(book.teach(161, 5).slots()).containsExactly(new SpellSlot(161, 5, 1), new SpellSlot(169, 1, 3));
    }

    @Test
    void aNewSpellTakesTheFirstFreeCell() {
        assertThat(book.teach(164, 2).slots()).containsExactly(new SpellSlot(161, 3, 1), new SpellSlot(169, 1, 3),
                new SpellSlot(164, 2, 2));
    }

    @Test
    void aSpellLearntWithAFullBarStaysOutOfIt() {
        Spellbook full = new Spellbook(IntStream.rangeClosed(1, Spellbook.BAR_SIZE)
                .mapToObj(position -> new SpellSlot(1000 + position, 1, position)).toList());
        Spellbook almostFull = new Spellbook(IntStream.rangeClosed(1, Spellbook.BAR_SIZE - 1)
                .mapToObj(position -> new SpellSlot(1000 + position, 1, position)).toList());

        assertThat(full.teach(5, 1).find(5)).contains(new SpellSlot(5, 1, SpellSlot.NOT_IN_BAR));
        assertThat(almostFull.teach(5, 1).find(5)).contains(new SpellSlot(5, 1, Spellbook.BAR_SIZE));
    }

    @Test
    void forgettingALevelGoesDownOneStepUntilTheFirst() {
        assertThat(book.forgetLevel(161).orElseThrow().find(161)).contains(new SpellSlot(161, 2, 1));
        assertThat(book.teach(161, 2).forgetLevel(161).orElseThrow().find(161)).contains(new SpellSlot(161, 1, 1));
        assertThat(book.forgetLevel(169)).as("already at level 1").isEmpty();
        assertThat(book.forgetLevel(999)).as("unknown spell").isEmpty();
    }

    @Test
    void theBarEndsAtItsLastCell() {
        assertThat(book.moveTo(161, Spellbook.BAR_SIZE).orElseThrow().find(161))
                .contains(new SpellSlot(161, 3, Spellbook.BAR_SIZE));
        assertThat(book.moveTo(161, 1)).isPresent();
        assertThat(book.moveTo(161, Spellbook.BAR_SIZE + 1)).isEmpty();
        assertThat(book.moveTo(161, 0)).isEmpty();
        assertThat(book.moveTo(999, 2)).isEmpty();
    }

    @Test
    void spellsOutOfTheBarComeLast() {
        Spellbook mixed = new Spellbook(List.of(new SpellSlot(1, 1, SpellSlot.NOT_IN_BAR), new SpellSlot(2, 1, 5),
                new SpellSlot(3, 1, 2)));

        assertThat(mixed.byPosition()).extracting(SpellSlot::spellId).containsExactly(3, 2, 1);
    }

    @Test
    void twoBooksWithTheSameSpellsAreTheSame() {
        Spellbook same = new Spellbook(List.of(new SpellSlot(161, 3, 1), new SpellSlot(169, 1, 3)));

        assertThat(book).isEqualTo(same).hasSameHashCodeAs(same);
        assertThat(book.hashCode()).isNotZero();
        assertThat(book).isNotEqualTo(book.teach(161, 4)).isNotEqualTo("161");
    }
}
