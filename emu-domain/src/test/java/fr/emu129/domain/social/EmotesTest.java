package fr.emu129.domain.social;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

class EmotesTest {

    @Test
    void newCharactersOnlyKnowHowToSit() {
        assertThat(Emotes.STARTING.mask()).isEqualTo(1);
        assertThat(Emotes.STARTING.knows(1)).isTrue();
        assertThat(Emotes.STARTING.knows(2)).isFalse();
        assertThat(Emotes.STARTING.knows(0)).isFalse();
        assertThat(Emotes.STARTING.knows(65)).isFalse();
    }

    @Test
    void emotesAddUp() {
        Emotes all = Emotes.STARTING.with(List.of(2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 19, 21, 22, 23));
        assertThat(all.mask()).as("what every character used to know").isEqualTo(7_667_711L);
        assertThatIllegalArgumentException().isThrownBy(() -> Emotes.STARTING.with(List.of(0)));
    }

    @Test
    void someEmotesTakeSeveralItems() {
        GearEmote champion = new GearEmote(21, Set.of(8067, 8068, 8069), 3);
        assertThat(champion.isGivenBy(Set.of(8067, 8068, 1))).isFalse();
        assertThat(champion.isGivenBy(Set.of(8067, 8068, 8069, 1))).isTrue();
        assertThat(new GearEmote(23, Set.of(10054, 10055), 1).isGivenBy(Set.of(10055))).isTrue();
        assertThatIllegalArgumentException().isThrownBy(() -> new GearEmote(21, Set.of(8067), 2));
    }
}
