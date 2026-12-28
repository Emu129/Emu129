package fr.emu129.network.game;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MaskedAddressTest {

    @ParameterizedTest
    @CsvSource({
            "192.0.2.214:52344, ***.***.***.214",
            "192.0.2.214, ***.***.***.214",
            "2001:db8:0:0:0:0:0:7a:52344, ***:7a"})
    void onlyTheEndOfTheAddressIsShown(String remoteAddress, String shown) {
        assertThat(MaskedAddress.of(remoteAddress)).isEqualTo(shown);
    }
}
