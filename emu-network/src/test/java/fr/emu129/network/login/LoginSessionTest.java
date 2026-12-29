package fr.emu129.network.login;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.SplittableRandom;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.emu129.application.port.in.account.AuthenticationResult;
import fr.emu129.application.port.in.account.LoginTokenUseCase;
import fr.emu129.application.port.out.CharacterCountStore;
import fr.emu129.application.port.out.GameServerLink;
import fr.emu129.application.port.out.GameServers;
import fr.emu129.application.port.out.LoginToken;
import fr.emu129.domain.account.Account;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.PasswordHash;
import fr.emu129.domain.account.SecretChallenge;
import fr.emu129.domain.account.Username;
import fr.emu129.domain.account.VipMembership;
import fr.emu129.network.transport.RecordingSink;
import fr.emu129.protocol.codec.ConnectionKey;
import fr.emu129.protocol.codec.PasswordCipher;

class LoginSessionTest {

    private static final Account ADMIN = new Account(new AccountId(1), new Username("admin"), new PasswordHash("x"),
            "Admin", new SecretChallenge("Who ?", "me"), 0, false);

    private final FakeGameServerLink gameServer = new FakeGameServerLink();
    private GameServers gameServers = GameServers.only(1, gameServer);
    private final LoginConnections connections = new LoginConnections(gameServers);
    private final RecordingSink sink = new RecordingSink();
    private final FakeLoginTokens loginTokens = new FakeLoginTokens();
    private final LoginUseCases useCases = new LoginUseCases(
            (username, password) -> username.equals("admin") && password.equals("secret")
                    ? new AuthenticationResult.Authenticated(ADMIN)
                    : new AuthenticationResult.InvalidCredentials(),
            loginTokens, new FakeCharacterCounts(Map.of(1, 2, 7, 3, 99, 5)),
            accountId -> new VipMembership(5000));
    private final LoginSession session = newSession(sink);

    private ConnectionKey key;

    /** Un seul jeton valable, « ~token », pour le compte admin ; une fois en jeu, il ne sert qu'à s'y reconnecter. */
    private static final class FakeLoginTokens implements LoginTokenUseCase {

        private boolean kept;

        @Override
        public LoginToken issueLoginToken(AccountId accountId) {
            return new LoginToken("~token");
        }

        @Override
        public AuthenticationResult authenticateWithToken(String username, String token) {
            return !kept && username.equals("admin") && token.equals("~token")
                    ? new AuthenticationResult.Authenticated(ADMIN)
                    : new AuthenticationResult.InvalidCredentials();
        }

        @Override
        public AuthenticationResult authenticateGame(String username, String token) {
            return username.equals("admin") && token.equals("~token")
                    ? new AuthenticationResult.Authenticated(ADMIN)
                    : new AuthenticationResult.InvalidCredentials();
        }

        @Override
        public void keepForReconnection(AccountId accountId, String token) {
            kept |= accountId.equals(ADMIN.id()) && token.equals("~token");
        }

        @Override
        public void consumeLoginToken(String token) {
            throw new UnsupportedOperationException("The game keeps its token");
        }
    }

    /** Ce que les serveurs de jeu ont enregistré pour le compte admin. */
    private record FakeCharacterCounts(Map<Integer, Integer> counts) implements CharacterCountStore {

        @Override
        public Map<Integer, Integer> findByAccount(AccountId accountId) {
            return accountId.equals(ADMIN.id()) ? counts : Map.of();
        }

        @Override
        public void update(int serverId, AccountId accountId, int characters) {
            throw new UnsupportedOperationException("Written by the game servers");
        }

        @Override
        public void replaceAll(int serverId, Map<AccountId, Integer> characters) {
            throw new UnsupportedOperationException("Written by the game servers");
        }
    }

    private static void logInWithToken(LoginSession login, RecordingSink target) {
        login.onConnected();
        ConnectionKey loginKey = new ConnectionKey(target.last().substring(2));
        login.onMessage("1.29.1");
        login.onMessage("admin");
        login.onMessage(PasswordCipher.encrypt("~token", loginKey));
    }

    private LoginSession newSession(RecordingSink target) {
        return newSession(target, "");
    }

    private LoginSession newSession(RecordingSink target, String requiredClientVersion) {
        ClientVersionPolicy versions = new ClientVersionPolicy("1.29.1", requiredClientVersion);
        return new LoginSession(target, new LoginSettings(versions, 1000, "127.0.0.1", false), useCases,
                gameServers, new SplittableRandom(1), connections);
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
        assertThat(sink.sent()).endsWith("Av5000", "AxK1000|1,2");

        session.onMessage("AX1");
        assertThat(sink.last()).isEqualTo("AYK127.0.0.1:5555;ticket");
        assertThat(sink.isClosed()).isFalse();
    }

    @Test
    void everyGameServerIsProposedWithItsOwnCharactersAndTicket() {
        FakeGameServerLink second = new FakeGameServerLink();
        FakeGameServerLink stopped = new FakeGameServerLink();
        stopped.goOffline();
        Map<Integer, GameServerLink> links = new LinkedHashMap<>();
        links.put(22, second);
        links.put(1, gameServer);
        links.put(7, stopped);
        gameServers = new GameServers(links);
        second.listenOn(5556);
        LoginSession choosing = newSession(sink);

        logIn(choosing, sink);
        assertThat(sink.sent()).contains("AH22;1;110;1|1;1;110;1|7;0;110;1");
        choosing.onMessage("Ax");
        // le serveur 7 est éteint, le 99 n'est plus déclaré
        assertThat(sink.last()).isEqualTo("AxK1000|1,2|7,3");
        choosing.onMessage("AX22");
        assertThat(sink.last()).isEqualTo("AYK127.0.0.1:5556;ticket");
        choosing.onMessage("AX7");
        assertThat(sink.last()).isEqualTo("AXEd");
        int sent = sink.sent().size();
        choosing.onMessage("AX3");
        assertThat(sink.sent()).as("unknown server").hasSize(sent);
    }

    @Test
    void aStoppedGameServerIsShownOfflineAndCannotBeChosen() {
        gameServer.goOffline();

        logIn(session, sink);
        assertThat(sink.sent()).contains("AH1;0;110;1");

        session.onMessage("AX1");
        assertThat(sink.last()).isEqualTo("AXEd");
        assertThat(sink.isClosed()).isFalse();
    }

    @Test
    void wrongVersionClosesTheConnection() {
        session.onMessage("1.29.0");
        assertThat(sink.last()).isEqualTo("AlEv1.29.1");
        assertThat(sink.isClosed()).isTrue();
    }

    @Test
    void aClientFromBeforeTheRequiredVersionIsToldToUpdate() {
        LoginSession strict = newSession(sink, "1.2.0");
        strict.onMessage("1.29.1");
        assertThat(sink.last()).isEqualTo("AlEv1.2.0");
        assertThat(sink.isClosed()).isTrue();
    }

    @Test
    void anUpToDateClientLogsIn() {
        LoginSession strict = newSession(sink, "1.2.0");
        strict.onConnected();
        ConnectionKey loginKey = new ConnectionKey(sink.last().substring(2));
        strict.onMessage("Alaxar 1.2.0");
        strict.onMessage("admin");
        strict.onMessage(PasswordCipher.encrypt("secret", loginKey));
        assertThat(sink.sent()).contains("AlK0");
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
        gameServer.enter(ADMIN.id());

        RecordingSink other = new RecordingSink();
        logIn(newSession(other), other);

        assertThat(gameServer.isPlaying(ADMIN.id())).isFalse();
        assertThat(other.last()).isEqualTo("AlEd");
        assertThat(other.isClosed()).isTrue();
    }

    @Test
    void loggingInAgainOnceTheKickedGameIsGoneSucceeds() {
        gameServer.enter(ADMIN.id());
        RecordingSink first = new RecordingSink();
        logIn(newSession(first), first);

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

    @Test
    void aLoginTokenReplacesThePasswordAndBringsTheClientBack() {
        logInWithToken(session, sink);
        assertThat(sink.sent()).containsSubsequence("AdAdmin", "AlK0");
        assertThat(sink.isClosed()).isFalse();
        assertThat(loginTokens.kept).isTrue();
        session.onDisconnected();

        // changer de personnage : le client renvoie le même jeton
        RecordingSink again = new RecordingSink();
        logInWithToken(newSession(again), again);
        assertThat(again.sent()).containsSubsequence("AdAdmin", "AlK0");
        assertThat(again.isClosed()).isFalse();
    }

    @Test
    void theLoginTokenSurvivesTheReconnectionAfterClosingAPreviousConnection() {
        gameServer.enter(ADMIN.id());
        RecordingSink first = new RecordingSink();
        logInWithToken(newSession(first), first);
        assertThat(first.last()).isEqualTo("AlEd");
        assertThat(loginTokens.kept).isFalse();

        // le client se reconnecte de lui-même avec le même « mot de passe »
        RecordingSink second = new RecordingSink();
        logInWithToken(newSession(second), second);
        assertThat(second.sent()).contains("AlK0").doesNotContain("AlEd");
    }

    @Test
    void anInvalidTokenIsCheckedAsAPassword() {
        session.onMessage("1.29.1");
        session.onMessage("admin");
        session.onMessage(PasswordCipher.encrypt("~other", key));
        assertThat(sink.last()).isEqualTo("AlEf");
        assertThat(sink.isClosed()).isTrue();
    }
}
