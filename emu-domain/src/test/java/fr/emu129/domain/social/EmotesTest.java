package fr.emu129.domain.social;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class EmotesTest {

    @Test
    void startingCharactersCanSitAndWaveButNotEverything() {
        assertThat(Emotes.STARTING.knows(1)).isTrue();
        assertThat(Emotes.STARTING.knows(2)).isTrue();
        assertThat(Emotes.STARTING.knows(0)).isFalse();
        assertThat(Emotes.STARTING.knows(65)).isFalse();
        assertThat(new Emotes(0b100).knows(3)).isTrue();
        assertThat(new Emotes(0b100).knows(1)).isFalse();
    }
}
