package fr.emu129.network.transport;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import fr.emu129.protocol.codec.ConnectionKey;
import fr.emu129.protocol.codec.PasswordCipher;
import fr.emu129.protocol.outgoing.LoginResponse;

class PacketSecretsTest {

    private static final ConnectionKey KEY = new ConnectionKey("abcdefghijklmnopqrstuvwxyzabcdef");
    private static final String TICKET = "secret-ticket";

    @Test
    void neitherTheKeyNorThePasswordIsLogged() {
        assertThat(PacketSecrets.maskSent(new LoginResponse.ConnectionKey(KEY.value()).encode())).isEqualTo("HC***");
        assertThat(PacketSecrets.maskReceived(PasswordCipher.encrypt("hunter2", KEY))).isEqualTo("#1***");
    }

    @Test
    void gameTicketsAreMaskedButNotTheAddressOfTheServer() {
        assertThat(PacketSecrets.maskSent(new LoginResponse.PlainGameServerAddress("127.0.0.1", 5555, TICKET).encode()))
                .isEqualTo("AYK127.0.0.1:5555;***");
        String encrypted = new LoginResponse.EncryptedGameServerAddress("127.0.0.1", 5555, TICKET).encode();
        assertThat(PacketSecrets.maskSent(encrypted)).isEqualTo(encrypted.replace(TICKET, "***"));
        assertThat(PacketSecrets.maskReceived("AT" + TICKET)).isEqualTo("AT***");
    }

    @Test
    void theSecretAnswerIsMaskedWhenACharacterIsDeleted() {
        assertThat(PacketSecrets.maskReceived("AD12|my answer")).isEqualTo("AD12|***");
        assertThat(PacketSecrets.maskReceived("AD12")).isEqualTo("AD12");
        assertThat(PacketSecrets.maskReceived("KK0|12______")).isEqualTo("KK0|***");
    }

    @Test
    void otherPacketsAreLeftAlone() {
        assertThat(List.of("BM*|AT the zaap|", "GA001chi", "AX4007", ""))
                .allSatisfy(message -> assertThat(PacketSecrets.maskReceived(message)).isEqualTo(message));
        assertThat(PacketSecrets.maskSent("GDM|7411|0711291819|key")).isEqualTo("GDM|7411|0711291819|key");
    }
}
