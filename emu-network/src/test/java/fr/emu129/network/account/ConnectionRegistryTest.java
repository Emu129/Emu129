package fr.emu129.network.account;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.account.AccountId;
import fr.emu129.network.transport.RecordingSink;

/** Un compte n'a qu'une connexion par serveur. */
class ConnectionRegistryTest {

    private static final AccountId ACCOUNT = new AccountId(1);
    private static final AccountId OTHER_ACCOUNT = new AccountId(2);

    private final ConnectionRegistry connections = new ConnectionRegistry("game");
    private final RecordingSink first = new RecordingSink();
    private final RecordingSink second = new RecordingSink();

    @Test
    void aSecondConnectionReplacesTheFirst() {
        connections.opened(ACCOUNT, first);
        connections.opened(ACCOUNT, second);

        assertThat(first.isClosed()).isTrue();
        assertThat(second.isClosed()).isFalse();
    }

    @Test
    void openingTheSameConnectionTwiceChangesNothing() {
        connections.opened(ACCOUNT, first);
        connections.opened(ACCOUNT, first);

        assertThat(first.isClosed()).isFalse();
    }

    @Test
    void disconnectingAnAccountClosesItsConnectionOnce() {
        connections.opened(ACCOUNT, first);
        connections.opened(OTHER_ACCOUNT, second);

        assertThat(connections.disconnect(ACCOUNT)).isTrue();
        assertThat(connections.disconnect(ACCOUNT)).as("nothing left to close").isFalse();

        assertThat(first.isClosed()).isTrue();
        assertThat(second.isClosed()).isFalse();
    }

    @Test
    void aNewcomerClosesTheOtherConnectionButNeverItself() {
        connections.opened(ACCOUNT, first);

        assertThat(connections.disconnectOther(ACCOUNT, first)).isFalse();
        assertThat(connections.disconnectOther(OTHER_ACCOUNT, second)).isFalse();
        assertThat(first.isClosed()).isFalse();

        assertThat(connections.disconnectOther(ACCOUNT, second)).isTrue();
        assertThat(first.isClosed()).isTrue();
        assertThat(second.isClosed()).isFalse();
    }

    @Test
    void aClosedConnectionIsForgottenOnlyIfItIsStillTheOneOfTheAccount() {
        connections.opened(ACCOUNT, first);
        connections.closed(ACCOUNT, second);
        assertThat(connections.disconnect(ACCOUNT)).as("still registered").isTrue();

        connections.opened(ACCOUNT, second);
        connections.closed(ACCOUNT, second);
        assertThat(connections.disconnect(ACCOUNT)).isFalse();
    }
}
