package fr.emu129.protocol.codec;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class AddressCipherTest {

    @Test
    void encryptsIpTwoCharactersPerOctet() {
        assertThat(AddressCipher.encryptIp("127.0.0.1")).isEqualTo("7?000001");
        assertThat(AddressCipher.decryptIp(AddressCipher.encryptIp("192.168.1.20"))).isEqualTo("192.168.1.20");
    }

    @Test
    void encryptsPortInThreeCharacters() {
        // 5555 = 1 × 4096 + 22 × 64 + 51 → b, w, Z
        assertThat(AddressCipher.encryptPort(5555)).isEqualTo("bwZ");
        assertThat(AddressCipher.decryptPort("bwZ")).isEqualTo(5555);
    }
}
