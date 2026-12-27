package fr.emu129.domain.house;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class AccessCodeTest {

    @Test
    void aCodeOnlyOpensWithTheSameSymbolsInTheSameSlots() {
        AccessCode code = AccessCode.parse("12______").orElseThrow();

        assertThat(code.locks()).isTrue();
        assertThat(code.opensWith(AccessCode.parse("12______").orElseThrow())).isTrue();
        assertThat(code.opensWith(AccessCode.parse("_12_____").orElseThrow())).isFalse();
        assertThat(code.opensWith(AccessCode.NONE)).isFalse();
        assertThat(code).as("never written in a log").hasToString("AccessCode[set]");
    }

    @Test
    void emptySlotsAreNoCode() {
        assertThat(AccessCode.parse("________")).contains(AccessCode.NONE);
        assertThat(AccessCode.parse("")).contains(AccessCode.NONE);
        assertThat(AccessCode.NONE.locks()).isFalse();
        assertThat(AccessCode.NONE.opensWith(new AccessCode("7"))).isTrue();
    }

    @Test
    void refusesWhatTheClientCannotWrite() {
        assertThat(AccessCode.parse("123456789")).isEmpty();
        assertThat(AccessCode.parse("12a")).isEmpty();
    }
}
