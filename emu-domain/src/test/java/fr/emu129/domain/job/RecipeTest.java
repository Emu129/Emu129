package fr.emu129.domain.job;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;

class RecipeTest {

    private static final Recipe BREAD = new Recipe(468, Map.of(285, 1, 311, 2));

    @Test
    void whatIsMissingDependsOnWhatIsOwned() {
        assertThat(BREAD.missingFor(3, Map.of())).isEqualTo(Map.of(285, 3, 311, 6));
        assertThat(BREAD.missingFor(3, Map.of(285, 3, 311, 4, 99, 1))).isEqualTo(Map.of(311, 2));
        assertThat(BREAD.missingFor(1, Map.of(285, 1, 311, 2))).isEmpty();
    }
}
