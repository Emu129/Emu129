package fr.emu129.application.service.admin;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.out.SeasonResetStore;
import fr.emu129.application.service.maintenance.RestartCountdown;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.ManualFightScheduler;

class SeasonResetCommandTest {

    private final Set<Integer> requested = new HashSet<>();
    private final SeasonResetStore store = new SeasonResetStore() {
        @Override
        public void request(int serverId) {
            requested.add(serverId);
        }

        @Override
        public void cancel(int serverId) {
            requested.remove(serverId);
        }
    };

    @Test
    void theNameOfTheServerConfirmsTheReset() {
        assertThat(answer(true)).contains("NEWSEASON Lithiniel");
        assertThat(answer(true, "Eratz")).contains("NEWSEASON Lithiniel");
        assertThat(requested).isEmpty();

        assertThat(answer(true, "lithiniel")).contains("sans aucun personnage");
        assertThat(requested).containsExactly(643);

        assertThat(answer(true, "CANCEL")).contains("gardera ses personnages");
        assertThat(requested).isEmpty();
    }

    @Test
    void aSaveSharedWithTheAccountsIsNeverReset() {
        assertThat(answer(false, "Lithiniel")).contains("impossible");
        assertThat(requested).isEmpty();
    }

    private String answer(boolean supported, String... arguments) {
        RestartCountdown countdown = new RestartCountdown(new InMemoryPresence(), new ManualFightScheduler(), () -> { });
        ConsoleReply reply = new ServerCommands(countdown, new SeasonResets(643, "Lithiniel", supported, store))
                .commands().get(1).action().run(null, List.of(arguments));
        return reply.lines().getFirst().text();
    }
}
