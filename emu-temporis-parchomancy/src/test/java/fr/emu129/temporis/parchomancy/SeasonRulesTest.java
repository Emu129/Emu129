package fr.emu129.temporis.parchomancy;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SeasonRulesTest {

    @Test
    void theSetsOfTheTwelveClassesHaveFivePiecesEach() {
        assertThat(SeasonRules.classSets()).hasSize(60).doesNotHaveDuplicates();
    }

    @Test
    void everyCharacteristicOfEveryClassKeepsASinglePrice() {
        assertThat(new ParchomancyPlugin().texts("classes", "fr").lines()).hasSize(72)
                .allMatch(line -> line.matches("G\\[\\d+]\\.b1[0-5] = \\[\\[0, \\d(, \\d)?]];"));
    }
}
