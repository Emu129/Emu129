package fr.emu129.network.login;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.SplittableRandom;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.emu129.application.port.in.account.AuthenticationResult;
import fr.emu129.application.port.out.GameTicket;
import fr.emu129.domain.account.Account;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.PasswordHash;
import fr.emu129.domain.account.SecretChallenge;
import fr.emu129.domain.account.Username;
import fr.emu129.network.account.AccountConnections;
import fr.emu129.network.transport.RecordingSink;
import fr.emu129.protocol.codec.ConnectionKey;
import fr.emu129.protocol.codec.PasswordCipher;

class LoginSessionTest {

    private static final Account ADMIN = new Account(new AccountId(1), new Username("admin"), new PasswordHash("x"),
            "Admin", new SecretChallenge("Who ?", "me"), 0, false);

    private final AccountConnections connections = new AccountConnections();
    private final RecordingSink sink = new RecordingSink();
    private final LoginUseCases useCases = new LoginUseCases(
            (username, password) -> username.equals("admin") && password.equals("secret")
                    ? new AuthenticationResult.Authenticated(ADMIN)
                    : new AuthenticationResult.InvalidCredentials(),
            accountId -> 2,
            accountId -> new GameTicket("ticket"));
    private final LoginSession session = newSession(sink);

    private ConnectionKey key;

    private LoginSession newSession(RecordingSink target) {
        return new LoginSession(target, new LoginSettings("1.29.1", 1, 1000, "127.0.0.1", false), useCases,
                () -> 5555, new SplittableRandom(1), connections);
    }

    private static void logIn(LoginSession login, RecordingSink target) {
        login.onConnected();
        ConnectionKey loginKey = new ConnectionKey(target.last().substring(2));
        login.onMessage("1.29.1");
        login.onMessage("admin");
        login.onMessage(PasswordCipher.encrypt("secret", loginKey));
    }

    @BeforeEach
    void connect() {
        session.onConnected();
        key = new ConnectionKey(sink.last().substring(2));
    }

    @Test
    void fullLoginFlow() {
        session.onMessage("1.29.1");
        session.onMessage("admin");
        session.onMessage(PasswordCipher.encrypt("secret", key));
        assertThat(sink.sent()).containsSubsequence("AdAdmin", "Ac0", "AH1;1;110;1", "AlK0", "AQWho+?");

        session.onMessage("Ax");
        assertThat(sink.last()).isEqualTo("AxK1000|1,2");

        session.onMessage("AX1");
        assertThat(sink.last()).isEqualTo("AYK127.0.0.1:5555;ticket");
        assertThat(sink.isClosed()).isFalse();
    }

    @Test
    void wrongVersionClosesTheConnection() {
        session.onMessage("1.29.0");
        assertThat(sink.last()).isEqualTo("AlEv1.29.1");
        assertThat(sink.isClosed()).isTrue();
    }

    @Test
    void wrongOrGarbledPasswordIsRefused() {
        session.onMessage("1.29.1");
        session.onMessage("admin");
        session.onMessage("not-encrypted");
        assertThat(sink.last()).isEqualTo("AlEf");
        assertThat(sink.isClosed()).isTrue();
    }

    @Test
    void loggingInFromAnotherComputerClosesTheGameConnection() {
        RecordingSink game = new RecordingSink();
        connections.enteredGame(ADMIN.id(), game);

        RecordingSink other = new RecordingSink();
        logIn(newSession(other), other);

        assertThat(game.isClosed()).isTrue();
        assertThat(other.last()).isEqualTo("AlEd");
        assertThat(other.isClosed()).isTrue();
    }

    @Test
    void loggingInAgainOnceTheKickedGameIsGoneSucceeds() {
        RecordingSink game = new RecordingSink();
        connections.enteredGame(ADMIN.id(), game);
        RecordingSink first = new RecordingSink();
        logIn(newSession(first), first);
        connections.gameClosed(ADMIN.id(), game);

        RecordingSink second = new RecordingSink();
        logIn(newSession(second), second);

        assertThat(second.sent()).contains("AlK0").doesNotContain("AlEd");
        assertThat(second.isClosed()).isFalse();
    }

    @Test
    void aSecondLoginClosesTheFirstOneStillChoosingItsServer() {
        session.onMessage("1.29.1");
        session.onMessage("admin");
        session.onMessage(PasswordCipher.encrypt("secret", key));

        RecordingSink other = new RecordingSink();
        logIn(newSession(other), other);

        assertThat(sink.isClosed()).isTrue();
        assertThat(other.last()).isEqualTo("AlEd");
    }

    @Test
    void aClosedLoginIsForgotten() {
        session.onMessage("1.29.1");
        session.onMessage("admin");
        session.onMessage(PasswordCipher.encrypt("secret", key));
        session.onDisconnected();

        RecordingSink other = new RecordingSink();
        logIn(newSession(other), other);

        assertThat(sink.isClosed()).isFalse();
        assertThat(other.sent()).contains("AlK0").doesNotContain("AlEd");
    }
}
