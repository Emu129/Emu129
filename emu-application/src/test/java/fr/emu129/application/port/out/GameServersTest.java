package fr.emu129.application.port.out;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FakeGameServer;
import fr.emu129.domain.account.AccountId;

class GameServersTest {

    private static final AccountId ACCOUNT = new AccountId(1);

    @Test
    void theCharactersOfEveryServerAreGatheredInTheOrderOfTheList() {
        FakeGameServer first = new FakeGameServer();
        FakeGameServer second = new FakeGameServer();
        CharacterSummary iop = new CharacterSummary("Iop", 8, 12);
        CharacterSummary cra = new CharacterSummary("Cra", 9, 1);
        first.addCharacter(ACCOUNT, iop);
        second.addCharacter(ACCOUNT, cra);
        Map<Integer, GameServerLink> links = new LinkedHashMap<>();
        links.put(22, first);
        links.put(1, second);
        GameServers servers = new GameServers(links);

        assertThat(servers.byId().keySet()).containsExactly(22, 1);
        assertThat(servers.characters(ACCOUNT)).containsExactly(iop, cra);
        assertThat(servers.charactersByServer(ACCOUNT))
                .containsExactly(Map.entry(22, List.of(iop)), Map.entry(1, List.of(cra)));
        assertThat(servers.find(1)).containsSame(second);
        assertThat(servers.find(2)).isEmpty();
    }

    @Test
    void aLoginServerNeedsAGameServer() {
        assertThatThrownBy(() -> new GameServers(Map.of())).isInstanceOf(IllegalArgumentException.class);
    }
}
