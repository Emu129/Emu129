package fr.emu129.domain.world.cipher;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class MapCipherTest {

    @Test
    void hexKeyIsAnEscapedText() {
        assertThat(MapCipher.decodeKey("41253242")).isEqualTo("A+");
    }

    @Test
    void encodingEscapesPercentSoThatDecodingGivesTheKeyBack() {
        String key = "a%41 b~";

        assertThat(MapCipher.decodeKey(MapCipher.encodeKey(key))).isEqualTo(key);
    }

    @Test
    void shiftIsTwiceTheChecksumOfTheKey() {
        // (1 + 2 + 3) % 16 = 6 (A=65→1, B=66→2, C=67→3)
        assertThat(MapCipher.shift("ABC")).isEqualTo(12);
    }

    @Test
    void decryptionReversesTheRepeatedXorStartingAtTheShift() {
        String key = new SyntheticMaps(1).key(7);
        String plain = "HhaaeaaaaaGhaaeaaaaW";

        assertThat(MapCipher.decrypt(SyntheticMaps.encrypt(plain, key), key)).isEqualTo(plain);
    }
}
