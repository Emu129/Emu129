package fr.emu129.domain.character;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class TitleTest {

    private static final String LONGEST = "a".repeat(Title.MAX_PARAMETER_LENGTH);

    @Test
    void aTitleWithoutParameterHasAnEmptyOne() {
        assertThat(new Title(1)).isEqualTo(new Title(1, ""));
    }

    @Test
    void aTitleIdStartsAtOne() {
        assertThatThrownBy(() -> new Title(0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Title(-3)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aParameterHoldsUpToThirtyCharacters() {
        assertThat(new Title(5, LONGEST).parameter()).isEqualTo(LONGEST);
        assertThat(Title.isValidParameter(LONGEST)).isTrue();
        assertThatThrownBy(() -> new Title(5, LONGEST + "a")).isInstanceOf(IllegalArgumentException.class);
        assertThat(Title.isValidParameter(LONGEST + "a")).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"a;b", "a|b", "a,b", "a*b", "a\nb", "a\u001fb"})
    void aParameterCarriesNoneOfTheSeparatorsOfThePacket(String parameter) {
        assertThat(Title.isValidParameter(parameter)).isFalse();
        assertThatThrownBy(() -> new Title(5, parameter)).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "Goule", "Jean Bon", "l'Élu-du_Nord !", "a+b", "a:b", "a)b", "a-b", "a<b", "a}b"})
    void anyOtherTextIsAccepted(String parameter) {
        assertThat(Title.isValidParameter(parameter)).isTrue();
        assertThat(new Title(5, parameter).parameter()).isEqualTo(parameter);
    }

    @Test
    void aMissingParameterIsRefused() {
        assertThat(Title.isValidParameter(null)).isFalse();
        assertThatThrownBy(() -> new Title(5, null)).isInstanceOf(NullPointerException.class);
    }
}
