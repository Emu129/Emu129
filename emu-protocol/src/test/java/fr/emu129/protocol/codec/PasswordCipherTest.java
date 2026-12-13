package fr.emu129.protocol.codec;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class PasswordCipherTest {

    private static final ConnectionKey KEY = new ConnectionKey("abcdefghijklmnopqrstuvwxyzabcdef");

    @Test
    void encryptsLikeTheClient() {
        // 'a' = 97 = 6 × 16 + 1 ; clé 'a' = 97 → (6 + 97) % 64 = 39 'N', (1 + 97) % 64 = 34 'I'
        assertThat(PasswordCipher.encrypt("a", KEY)).isEqualTo("#1NI");
    }

    @Test
    void decryptIsTheInverseOfEncrypt() {
        assertThat(PasswordCipher.decrypt(PasswordCipher.encrypt("Mot2Passe!", KEY), KEY)).isEqualTo("Mot2Passe!");
    }

    @Test
    void rejectsMalformedInput() {
        assertThatThrownBy(() -> PasswordCipher.decrypt("abc", KEY)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PasswordCipher.decrypt("#1!!", KEY)).isInstanceOf(IllegalArgumentException.class);
    }
}
