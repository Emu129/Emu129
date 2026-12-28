package fr.emu129.protocol.outgoing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import fr.emu129.protocol.codec.AddressCipher;
import fr.emu129.protocol.codec.ConnectionKey;

/** Les messages du serveur de connexion et de l'entrée sur le serveur de jeu. */
class LoginEncodingTest {

    @Test
    void theLoginServerGreetsThenAcceptsOrRefuses() {
        assertThat(new LoginResponse.ConnectionKey("abcdef").encode()).isEqualTo("HCabcdef");
        assertThat(new LoginResponse.VersionRequired("1.29.1").encode()).isEqualTo("AlEv1.29.1");
        assertThat(new LoginResponse.InvalidCredentials().encode()).isEqualTo("AlEf");
        assertThat(new LoginResponse.AccountBanned().encode()).isEqualTo("AlEb");
        assertThat(new LoginResponse.PreviousConnectionClosed().encode()).isEqualTo("AlEd");
    }

    @Test
    void anAcceptedAccountLearnsItsNicknameItsRightsAndItsQuestion() {
        assertThat(new LoginResponse.Nickname("Rawz").encode()).isEqualTo("AdRawz");
        assertThat(new LoginResponse.Community(0).encode()).isEqualTo("Ac0");
        assertThat(new LoginResponse.AdminRights(true).encode()).isEqualTo("AlK1");
        assertThat(new LoginResponse.AdminRights(false).encode()).isEqualTo("AlK0");
        assertThat(new LoginResponse.SecretQuestion("Nom de mon chat ?").encode()).isEqualTo("AQNom+de+mon+chat+?");
        assertThat(new LoginResponse.QueuePosition(3, 10, 20, true, 7).encode()).isEqualTo("Af3|10|20|1|7");
        assertThat(new LoginResponse.QueuePosition(3, 10, 20, false, 7).encode()).isEqualTo("Af3|10|20|0|7");
    }

    @Test
    void theServerListGivesTheStateOfEachServer() {
        assertThat(new LoginResponse.ServerList(List.of(
                new ServerStatus(1, ServerStatus.State.ONLINE, 110, true),
                new ServerStatus(2, ServerStatus.State.OFFLINE, 0, false),
                new ServerStatus(3, ServerStatus.State.SAVING, 50, true))).encode())
                .isEqualTo("AH1;1;110;1|2;0;0;0|3;2;50;1");
        assertThat(new LoginResponse.ServerList(List.of()).encode()).isEqualTo("AH");
    }

    @Test
    void aServerIsListedWithItsCharactersOnlyWhenTheAccountHasSome() {
        assertThat(new LoginResponse.ServerCharacterCounts(31_536_000_000L,
                List.of(new LoginResponse.CharacterCount(1, 3))).encode())
                .isEqualTo("AxK31536000000|1,3");
        assertThat(new LoginResponse.ServerCharacterCounts(31_536_000_000L,
                List.of(new LoginResponse.CharacterCount(1, 1))).encode())
                .isEqualTo("AxK31536000000|1,1");
        assertThat(new LoginResponse.ServerCharacterCounts(31_536_000_000L,
                List.of(new LoginResponse.CharacterCount(1, 0))).encode())
                .isEqualTo("AxK31536000000");
    }

    @Test
    void anUnavailableGameServerIsAnnounced() {
        assertThat(new LoginResponse.GameServerDown().encode()).isEqualTo("AXEd");
    }

    @Test
    void theGameServerAddressIsSentEncryptedOrPlainWithTheTicket() {
        assertThat(new LoginResponse.PlainGameServerAddress("127.0.0.1", 5555, "ticket").encode())
                .isEqualTo("AYK127.0.0.1:5555;ticket");
        assertThat(new LoginResponse.EncryptedGameServerAddress("127.0.0.1", 5555, "ticket").encode())
                .isEqualTo("AXK" + AddressCipher.encryptIp("127.0.0.1") + AddressCipher.encryptPort(5555) + "ticket");
    }

    @Test
    void theGameServerAnswersTheTicketAndTheFirstRequests() {
        assertThat(new GameResponse.Hello().encode()).isEqualTo("HG");
        assertThat(new GameResponse.TicketAccepted().encode()).isEqualTo("ATK0");
        assertThat(new GameResponse.TicketRejected().encode()).isEqualTo("ATE");
        assertThat(new GameResponse.Region(0).encode()).isEqualTo("AV0");
        assertThat(new GameResponse.QueuePosition(4).encode()).isEqualTo("Af4|1|0|1|1");
        assertThat(new GameResponse.Pong(true).encode()).isEqualTo("qpong");
        assertThat(new GameResponse.Pong(false).encode()).isEqualTo("pong");
    }

    @Test
    void characterCreationSelectionAndDeletionHaveTheirAnswers() {
        assertThat(new GameResponse.RandomName("Bou-Tal").encode()).isEqualTo("APKBou-Tal");
        assertThat(new GameResponse.CharacterCreated().encode()).isEqualTo("AAK");
        assertThat(new GameResponse.CharacterCreationFailed(GameResponse.CharacterCreationFailed.Reason.NAME_REJECTED)
                .encode()).isEqualTo("AAEa");
        assertThat(new GameResponse.CharacterCreationFailed(GameResponse.CharacterCreationFailed.Reason.ACCOUNT_FULL)
                .encode()).isEqualTo("AAEf");
        assertThat(new GameResponse.CharacterCreationFailed(GameResponse.CharacterCreationFailed.Reason.OTHER)
                .encode()).isEqualTo("AAEF");
        assertThat(new GameResponse.CharacterDeletionFailed().encode()).isEqualTo("ADE");
        assertThat(new GameResponse.CharacterSelectionFailed().encode()).isEqualTo("ASE");
    }

    @Test
    void aConnectionKeyHasThirtyTwoLowercaseLetters() {
        ConnectionKey key = ConnectionKey.generate(new Random(42));

        assertThat(key.value()).hasSize(32).matches("[a-z]+");
        assertThat(ConnectionKey.generate(new Random(42))).isEqualTo(key);
        assertThat(ConnectionKey.generate(new Random(43))).isNotEqualTo(key);
        assertThat(key.value().chars().distinct().count()).isGreaterThan(5);
    }

    @Test
    void aKeyOfAnotherLengthIsRefused() {
        assertThatThrownBy(() -> new ConnectionKey("a".repeat(31))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ConnectionKey("a".repeat(33))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ConnectionKey(null)).isInstanceOf(IllegalArgumentException.class);
    }
}
