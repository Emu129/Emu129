package fr.emu129.domain.job;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Ce qu'une recette réussie rapporte au métier, selon sa taille et le niveau de l'artisan. */
class CraftingExperienceTest {

    @ParameterizedTest(name = "level {0}, {1} ingredients: {2} xp")
    @CsvSource({
        "1,1,1", "9,1,1", "10,1,0",
        "1,2,10", "59,2,10", "60,2,0",
        "9,3,0", "10,3,25", "79,3,25", "80,3,0",
        "19,4,0", "20,4,50", "99,4,50",
        "39,5,0", "40,5,100",
        "59,6,0", "60,6,250",
        "79,7,0", "80,7,500", "99,7,500",
        "50,8,0", "50,0,0",
        "100,1,0", "100,4,0", "100,7,0", "101,7,0"})
    void aRecipeTooSimpleOrTooHardForTheLevelTeachesNothing(int level, int ingredients, int experience) {
        assertThat(Crafting.experience(level, ingredients)).isEqualTo(experience);
    }

    @ParameterizedTest(name = "level {0}: {1} slots")
    @CsvSource({"1,2", "9,2", "10,3", "19,3", "20,4", "99,7", "100,9"})
    void slotsGrowWithTheLevel(int level, int slots) {
        assertThat(Crafting.slots(level)).isEqualTo(slots);
    }

    @ParameterizedTest(name = "level {0}, {1} ingredients: {2} %")
    @CsvSource({"1,1,50", "1,2,50", "10,1,100", "10,2,54", "10,3,54", "20,2,100", "20,3,59", "100,7,100",
        "100,8,99"})
    void aRecipeThatLeavesTwoEmptySlotsNeverFails(int level, int ingredients, int chance) {
        assertThat(Crafting.successChance(level, ingredients)).isEqualTo(chance);
    }
}
