package fr.emu129.network.login;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import fr.emu129.application.port.out.GameServerLink;
import fr.emu129.application.port.out.GameServers;
import fr.emu129.domain.account.AccountId;
import fr.emu129.network.transport.RecordingSink;

/** Un compte ne joue que d'un endroit à la fois, connexion et jeu confondus. */
class LoginConnectionsTest {

    private static final AccountId ACCOUNT = new AccountId(1);
    private static final AccountId OTHER_ACCOUNT = new AccountId(2);

    private final FakeGameServerLink gameServer = new FakeGameServerLink();
    private final LoginConnections connections = new LoginConnections(
            GameServers.only(1, gameServer));
    private final RecordingSink login = new RecordingSink();
    private final RecordingSink newcomer = new RecordingSink();

    @Test
    void aNewLoginClosesTheLoginAndTheGameConnectionsOfTheAccount() {
        connections.opened(ACCOUNT, login);
        gameServer.enter(ACCOUNT);

        assertThat(connections.disconnectOthers(ACCOUNT, newcomer)).isTrue();

        assertThat(login.isClosed()).isTrue();
        assertThat(gameServer.isPlaying(ACCOUNT)).isFalse();
        assertThat(newcomer.isClosed()).isFalse();
        assertThat(connections.disconnectOthers(ACCOUNT, newcomer)).as("nothing left to close").isFalse();
    }

    @Test
    void closingOnlyOneOfTheTwoConnectionsStillCounts() {
        connections.opened(ACCOUNT, login);
        assertThat(connections.disconnectOthers(ACCOUNT, newcomer)).isTrue();

        gameServer.enter(ACCOUNT);
        assertThat(connections.disconnectOthers(ACCOUNT, newcomer)).isTrue();
    }

    @Test
    void theGameIsClosedOnWhicheverServerItIs() {
        FakeGameServerLink other = new FakeGameServerLink();
        Map<Integer, GameServerLink> links = new LinkedHashMap<>();
        links.put(1, gameServer);
        links.put(2, other);
        LoginConnections both = new LoginConnections(new GameServers(links));
        gameServer.enter(ACCOUNT);
        other.enter(ACCOUNT);

        assertThat(both.disconnectOthers(ACCOUNT, newcomer)).isTrue();
        assertThat(gameServer.isPlaying(ACCOUNT)).isFalse();
        assertThat(other.isPlaying(ACCOUNT)).isFalse();
    }

    @Test
    void theOtherAccountsAreLeftAlone() {
        connections.opened(ACCOUNT, login);
        gameServer.enter(OTHER_ACCOUNT);

        assertThat(connections.disconnectOthers(ACCOUNT, login)).isFalse();

        assertThat(login.isClosed()).isFalse();
        assertThat(gameServer.isPlaying(OTHER_ACCOUNT)).isTrue();
    }

    /** Un serveur de jeu muet ferait attendre chaque connexion ; un bannissement, lui, est toujours tenté. */
    @Test
    void anOfflineGameServerIsOnlyAskedToCloseBannedAccounts() {
        gameServer.enter(ACCOUNT);
        gameServer.goOffline();

        assertThat(connections.disconnectOthers(ACCOUNT, newcomer)).isFalse();
        assertThat(gameServer.isPlaying(ACCOUNT)).isTrue();

        connections.disconnect(ACCOUNT);
        assertThat(gameServer.isPlaying(ACCOUNT)).isFalse();
    }

    @Test
    void aClosedLoginIsForgotten() {
        connections.opened(ACCOUNT, login);
        connections.closed(ACCOUNT, login);

        assertThat(connections.disconnectOthers(ACCOUNT, newcomer)).isFalse();
    }

    @Test
    void anAdministratorClosesEveryConnectionOfAnAccount() {
        connections.opened(ACCOUNT, login);
        gameServer.enter(ACCOUNT);
        gameServer.enter(OTHER_ACCOUNT);

        connections.disconnect(ACCOUNT);

        assertThat(login.isClosed()).isTrue();
        assertThat(gameServer.isPlaying(ACCOUNT)).isFalse();
        assertThat(gameServer.isPlaying(OTHER_ACCOUNT)).isTrue();
    }
}
