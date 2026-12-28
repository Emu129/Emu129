package fr.emu129.network.game;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.account.AccountId;
import fr.emu129.network.account.ConnectionRegistry;
import fr.emu129.network.transport.RecordingSink;

class LocalGameServerLinkTest {

    private static final AccountId ACCOUNT = new AccountId(3);

    private final ConnectionRegistry connections = new ConnectionRegistry("game");
    private final LocalGameServerLink link = new LocalGameServerLink(() -> 5555,
            accountId -> accountId.equals(ACCOUNT) ? 4 : 0, connections);

    @Test
    void givesThePortAndTheCharactersOfTheAccount() {
        assertThat(link.port()).isEqualTo(5555);
        assertThat(link.countCharacters(ACCOUNT)).isEqualTo(4);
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
