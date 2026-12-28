package fr.emu129.network.account;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.account.AccountId;
import fr.emu129.network.transport.RecordingSink;

/** Un compte n'a qu'une connexion au serveur de connexion et une au serveur de jeu. */
class AccountConnectionsTest {

    private static final AccountId ACCOUNT = new AccountId(1);
    private static final AccountId OTHER_ACCOUNT = new AccountId(2);

    private final AccountConnections connections = new AccountConnections();
    private final RecordingSink login = new RecordingSink();
    private final RecordingSink game = new RecordingSink();
    private final RecordingSink newcomer = new RecordingSink();

    @Test
    void aNewLoginClosesTheLoginAndTheGameConnectionsOfTheAccount() {
        connections.loggedIn(ACCOUNT, login);
        connections.enteredGame(ACCOUNT, game);

        assertThat(connections.disconnectOthers(ACCOUNT, newcomer)).isTrue();

        assertThat(login.isClosed()).isTrue();
        assertThat(game.isClosed()).isTrue();
        assertThat(newcomer.isClosed()).isFalse();
        assertThat(connections.disconnectOthers(ACCOUNT, newcomer)).as("nothing left to close").isFalse();
    }

    @Test
    void closingOnlyOneOfTheTwoConnectionsStillCounts() {
        connections.loggedIn(ACCOUNT, login);
        assertThat(connections.disconnectOthers(ACCOUNT, newcomer)).isTrue();

        connections.enteredGame(ACCOUNT, game);
        assertThat(connections.disconnectOthers(ACCOUNT, newcomer)).isTrue();
    }

    @Test
    void aConnectionNeverClosesItselfNorTheOnesOfAnotherAccount() {
        connections.loggedIn(ACCOUNT, login);
        connections.enteredGame(OTHER_ACCOUNT, game);

        assertThat(connections.disconnectOthers(ACCOUNT, login)).isFalse();
        assertThat(connections.disconnectOthers(new AccountId(3), newcomer)).isFalse();

        assertThat(login.isClosed()).isFalse();
        assertThat(game.isClosed()).isFalse();
    }

    @Test
    void aSecondConnectionOfTheSameKindReplacesTheFirst() {
        connections.enteredGame(ACCOUNT, game);
        connections.enteredGame(ACCOUNT, newcomer);
        assertThat(game.isClosed()).isTrue();
        assertThat(newcomer.isClosed()).isFalse();

        connections.loggedIn(ACCOUNT, login);
        connections.loggedIn(ACCOUNT, login);
        assertThat(login.isClosed()).as("registering the same connection twice changes nothing").isFalse();
    }

    @Test
    void aClosedConnectionIsForgottenOnlyIfItIsStillTheOneOfTheAccount() {
        connections.loggedIn(ACCOUNT, login);
        connections.enteredGame(ACCOUNT, game);

        connections.loginClosed(ACCOUNT, newcomer);
        connections.gameClosed(ACCOUNT, newcomer);
        assertThat(connections.disconnectOthers(ACCOUNT, newcomer)).as("both are still registered").isTrue();

        connections.loggedIn(ACCOUNT, login);
        connections.enteredGame(ACCOUNT, game);
        connections.loginClosed(ACCOUNT, login);
        connections.gameClosed(ACCOUNT, game);
        assertThat(connections.disconnectOthers(ACCOUNT, newcomer)).isFalse();
    }

    @Test
    void anAdministratorClosesEveryConnectionOfAnAccount() {
        RecordingSink otherGame = new RecordingSink();
        connections.loggedIn(ACCOUNT, login);
        connections.enteredGame(ACCOUNT, game);
        connections.enteredGame(OTHER_ACCOUNT, otherGame);

        connections.disconnect(ACCOUNT);

        assertThat(login.isClosed()).isTrue();
        assertThat(game.isClosed()).isTrue();
        assertThat(otherGame.isClosed()).isFalse();
        assertThat(connections.disconnectOthers(ACCOUNT, newcomer)).isFalse();
        connections.disconnect(new AccountId(3));
    }
}
