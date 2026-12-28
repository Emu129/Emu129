package fr.emu129.bootstrap.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class GameAddressTest {

    @Test
    void aContainerNameIsEnough() {
        assertThat(GameAddress.valueOf(" emu129-game ")).isEqualTo(new GameAddress("emu129-game", 5600, 8080));
    }

    @Test
    void portsCanBeGivenAndAreWrittenBack() {
        GameAddress address = GameAddress.valueOf("127.0.0.1:41000:42000");
        assertThat(address).isEqualTo(new GameAddress("127.0.0.1", 41000, 42000));
        assertThat(GameAddress.valueOf(address.toString())).isEqualTo(address);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "game:5600", "http://game", "game:a:b", "game:1:2:3"})
    void anythingElseIsRefused(String text) {
        assertThatThrownBy(() -> GameAddress.valueOf(text)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("game server address");
    }
}
