package fr.emu129.network.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import fr.emu129.application.port.out.CharacterSummary;
import fr.emu129.application.port.out.GameAdmission;
import fr.emu129.application.port.out.GameTicket;
import fr.emu129.domain.account.AccountId;
import fr.emu129.network.account.ConnectionRegistry;
import fr.emu129.network.transport.RecordingSink;
import fr.emu129.network.transport.TcpServer;
import fr.emu129.network.transport.TcpServerSettings;

class LocalGameServerLinkTest {

    private static final AccountId ACCOUNT = new AccountId(3);
    private static final CharacterSummary IOP = new CharacterSummary("Iop", 8, 12);

    private final ConnectionRegistry connections = new ConnectionRegistry("game");
    private final TcpServer server = new TcpServer(
            new TcpServerSettings("game", "127.0.0.1", 0, 1024, Duration.ofMinutes(1)), sink -> null);
    private final LocalGameServerLink link = new LocalGameServerLink(server,
            accountId -> new GameTicket("ticket" + accountId.value()),
            accountId -> accountId.equals(ACCOUNT) ? List.of(IOP) : List.of(), connections);

    @AfterEach
    void stop() {
        server.stop();
    }

    @Test
    void admitsPlayersOnceStarted() {
        assertThat(link.online()).isFalse();
        assertThat(link.admit(ACCOUNT)).isEmpty();

        server.start();

        assertThat(link.online()).isTrue();
        assertThat(link.admit(ACCOUNT)).contains(new GameAdmission(server.boundPort(), new GameTicket("ticket3")));
    }

    @Test
    void listsTheCharactersOfTheAccount() {
        assertThat(link.characters(ACCOUNT)).containsExactly(IOP);
    }

    @Test
    void closesTheGameConnectionOfTheAccount() {
        RecordingSink game = new RecordingSink();
        connections.opened(ACCOUNT, game);

        assertThat(link.disconnect(ACCOUNT)).isTrue();
        assertThat(game.isClosed()).isTrue();
        assertThat(link.disconnect(ACCOUNT)).isFalse();
    }
}
