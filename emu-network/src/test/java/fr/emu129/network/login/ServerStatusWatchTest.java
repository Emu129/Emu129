package fr.emu129.network.login;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import fr.emu129.application.port.out.GameServers;
import fr.emu129.domain.account.AccountId;
import fr.emu129.network.transport.RecordingSink;

class ServerStatusWatchTest {

    private final FakeGameServerLink gameServer = new FakeGameServerLink();
    private final GameServers gameServers = GameServers.only(1, gameServer);
    private final LoginConnections connections = new LoginConnections(gameServers);
    private final ServerStatusWatch watch = new ServerStatusWatch(gameServers, connections);

    @AfterEach
    void close() {
        watch.close();
    }

    @Test
    void thePlayersInFrontOfTheListLearnThatAServerStopped() {
        RecordingSink choosing = new RecordingSink();
        RecordingSink gone = new RecordingSink();
        connections.opened(new AccountId(1), choosing);
        connections.opened(new AccountId(2), gone);
        connections.closed(new AccountId(2), gone);

        watch.check();
        watch.check();
        assertThat(choosing.sent()).as("nothing changed").isEmpty();

        gameServer.goOffline();
        watch.check();
        watch.check();
        assertThat(choosing.sent()).containsExactly("AH1;0;110;1");
        assertThat(gone.sent()).isEmpty();
    }
}
