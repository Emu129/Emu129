package fr.emu129.network.login;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ClientVersionPolicyTest {

    private final ClientVersionPolicy open = new ClientVersionPolicy("1.29.1", "");
    private final ClientVersionPolicy strict = new ClientVersionPolicy("1.29.1", "1.2.0");

    @ParameterizedTest
    @ValueSource(strings = {"1.29.1", "Alaxar 1.2.0", "Alaxar 1.0.3", "Alaxar dev"})
    void everyClientOfOursEntersWithoutARequiredVersion(String announced) {
        assertThat(open.accepts(announced)).isTrue();
    }

    @Test
    void anotherVersionOfDofusIsRefused() {
        assertThat(open.accepts("1.29.0")).isFalse();
        assertThat(open.expected()).isEqualTo("1.29.1");
    }

    @ParameterizedTest
    @ValueSource(strings = {"Alaxar 1.2.0", "Alaxar 1.2.1", "Alaxar 1.10.0", "Alaxar 2.0.0", "Alaxar dev", "Alaxar dev 1a2b3c4"})
    void aRecentOrUnpublishedClientEnters(String announced) {
        assertThat(strict.accepts(announced)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"1.29.1", "1.2.0", "", "Alaxar 1.1.31", "Alaxar 1.0.99", "Alaxar 0.9.9"})
    void anOldClientIsToldTheRequiredVersion(String announced) {
        assertThat(strict.accepts(announced)).isFalse();
        assertThat(strict.expected()).isEqualTo("1.2.0");
    }

    @ParameterizedTest
    @ValueSource(strings = {"1.2", "v1.2.0", "1.2.x"})
    void theRequiredVersionIsWrittenWithThreeNumbers(String required) {
        assertThatIllegalArgumentException().isThrownBy(() -> new ClientVersionPolicy("1.29.1", required));
    }
}
