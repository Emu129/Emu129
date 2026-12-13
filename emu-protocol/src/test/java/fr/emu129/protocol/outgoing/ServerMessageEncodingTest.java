package fr.emu129.protocol.outgoing;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

/** Le format exact attendu par le client 1.29.1 (vérifié contre les sources d'iCore). */
class ServerMessageEncodingTest {

    private static final CharacterSummary BOU_TAL = new CharacterSummary(3, "Bou-Tal", 1, 81, 8, 1, 0xFF0000, -1, 0xFF);

    @Test
    void encodesLoginResponses() {
        assertThat(new LoginResponse.ServerList(List.of(new ServerStatus(1, ServerStatus.State.ONLINE, 110, true)))
                .encode()).isEqualTo("AH1;1;110;1");
        assertThat(new LoginResponse.SecretQuestion("Quelle couleur ?").encode()).isEqualTo("AQQuelle+couleur+?");
        assertThat(new LoginResponse.ServerCharacterCounts(31536000000L, 1, 0).encode()).isEqualTo("AxK31536000000");
        assertThat(new LoginResponse.ServerCharacterCounts(31536000000L, 1, 2).encode()).isEqualTo("AxK31536000000|1,2");
        assertThat(new LoginResponse.EncryptedGameServerAddress("127.0.0.1", 5555, "tic").encode())
                .isEqualTo("AXK7?000001bwZtic");
        assertThat(new LoginResponse.PlainGameServerAddress("127.0.0.1", 5555, "tic").encode())
                .isEqualTo("AYK127.0.0.1:5555;tic");
    }

    @Test
    void encodesCharacterList() {
        assertThat(new GameResponse.CharacterList(31536000000L, 1, List.of()).encode()).isEqualTo("ALK31536000000|0");
        assertThat(new GameResponse.CharacterList(31536000000L, 1, List.of(BOU_TAL)).encode())
                .isEqualTo("ALK31536000000|1|3;Bou-Tal;1;81;ff0000;-1;ff;,,,,;0;1;;;");
    }

    @Test
    void encodesCharacterSelection() {
        assertThat(new GameResponse.CharacterSelected(BOU_TAL).encode())
                .isEqualTo("ASK|3|Bou-Tal|1|8|1|81|ff0000|-1|ff|");
    }

    @Test
    void encodesCreationFailures() {
        assertThat(new GameResponse.CharacterCreationFailed(GameResponse.CharacterCreationFailed.Reason.NAME_REJECTED)
                .encode()).isEqualTo("AAEa");
        assertThat(new GameResponse.CharacterCreationFailed(GameResponse.CharacterCreationFailed.Reason.ACCOUNT_FULL)
                .encode()).isEqualTo("AAEf");
    }
}
