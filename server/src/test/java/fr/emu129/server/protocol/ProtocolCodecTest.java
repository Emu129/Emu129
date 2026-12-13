package fr.emu129.server.protocol;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class ProtocolCodecTest {

    private static final String KEY = "abcdefghijklmnopqrstuvwxyzabcdef";

    @Test
    void scramblesLikeTheClient() {
        // 'a' = 97 = 6*16 + 1 ; clé 'a' = 97 → (6+97)%64 = 39 'N', (1+97)%64 = 34 'I'
        assertThat(PasswordScrambler.scramble("a", KEY)).isEqualTo("#1NI");
    }

    @Test
    void unscrambleIsTheInverse() {
        String scrambled = PasswordScrambler.scramble("Mot2Passe!", KEY);
        assertThat(PasswordScrambler.unscramble(scrambled, KEY)).isEqualTo("Mot2Passe!");
        assertThatThrownBy(() -> PasswordScrambler.unscramble("abc", KEY)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void encodesGameServerAddress() {
        assertThat(AddressCodec.encodeIp("127.0.0.1")).isEqualTo("7?000001");
        assertThat(AddressCodec.decodeIp(AddressCodec.encodeIp("192.168.1.20"))).isEqualTo("192.168.1.20");
        assertThat(AddressCodec.encodePort(5555)).isEqualTo("bwZ");
        assertThat(AddressCodec.decodePort("bwZ")).isEqualTo(5555);
    }
}
