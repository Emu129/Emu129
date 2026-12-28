package fr.emu129.infrastructure.link;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.emu129.application.port.out.CharacterSummary;
import fr.emu129.application.port.out.GameAdmission;
import fr.emu129.application.port.out.GameServerLink;
import fr.emu129.application.port.out.GameTicket;
import fr.emu129.domain.account.AccountId;

/** Les deux bouts du lien, reliés par une vraie connexion locale. */
class RemoteGameServerLinkTest {

    private static final AccountId ACCOUNT = new AccountId(3);
    private static final String SECRET = "secret";
    private static final List<CharacterSummary> CHARACTERS = List.of(
            new CharacterSummary("Iop", 8, 12), new CharacterSummary("Cra-Cra", 9, 1));

    private final FakeGameServer gameServer = new FakeGameServer();
    private final AdjustableClock clock = new AdjustableClock();
    private final GameLinkEndpoint endpoint = new GameLinkEndpoint(gameServer, SECRET, "127.0.0.1", 0);
    private RemoteGameServerLink link;

    private static final class FakeGameServer implements GameServerLink {

        private final Set<AccountId> playing = new HashSet<>();
        private boolean online = true;
        private boolean broken;

        @Override
        public boolean online() {
            return online;
        }

        @Override
        public Optional<GameAdmission> admit(AccountId accountId) {
            return online ? Optional.of(new GameAdmission(5555, new GameTicket("t" + accountId.value())))
                    : Optional.empty();
        }

        @Override
        public List<CharacterSummary> characters(AccountId accountId) {
            if (broken) {
                throw new IllegalStateException("broken on purpose");
            }
            return CHARACTERS;
        }

        @Override
        public boolean disconnect(AccountId accountId) {
            return playing.remove(accountId);
        }
    }

    private static final class AdjustableClock extends Clock {

        private Instant now = Instant.EPOCH;

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    @BeforeEach
    void open() {
        endpoint.start();
        link = new RemoteGameServerLink("127.0.0.1", endpoint.boundPort(), SECRET, clock);
    }

    @AfterEach
    void close() {
        link.close();
        endpoint.stop();
    }

    @Test
    void carriesEveryQuestionToTheGameServer() {
        gameServer.playing.add(ACCOUNT);

        assertThat(link.online()).isTrue();
        assertThat(link.admit(ACCOUNT)).contains(new GameAdmission(5555, new GameTicket("t3")));
        assertThat(link.characters(ACCOUNT)).isEqualTo(CHARACTERS);
        assertThat(link.disconnect(ACCOUNT)).isTrue();
        assertThat(gameServer.playing).isEmpty();
        assertThat(link.disconnect(ACCOUNT)).isFalse();
    }

    @Test
    void aGameServerThatIsNotReadyIsOffline() {
        gameServer.online = false;

        assertThat(link.online()).isFalse();
        assertThat(link.admit(ACCOUNT)).isEmpty();
    }

    @Test
    void aFailureOfTheGameServerStaysOnItsSide() {
        gameServer.broken = true;

        assertThat(link.characters(ACCOUNT)).isEmpty();
        assertThat(link.online()).isTrue();
    }

    @Test
    void aStoppedGameServerIsOfflineUntilItComesBack() {
        int port = endpoint.boundPort();
        endpoint.stop();
        assertThat(link.online()).isFalse();
        assertThat(link.admit(ACCOUNT)).isEmpty();
        assertThat(link.characters(ACCOUNT)).isEmpty();
        assertThat(link.disconnect(ACCOUNT)).isFalse();

        GameLinkEndpoint restarted = new GameLinkEndpoint(gameServer, SECRET, "127.0.0.1", port);
        restarted.start();
        try {
            assertThat(link.online()).as("still left alone").isFalse();
            clock.now = clock.now.plus(RemoteGameServerLink.PAUSE);
            assertThat(link.online()).isTrue();
        } finally {
            restarted.stop();
        }
    }

    /** Un port qui accepte la connexion sans jamais répondre : seule la première question attend. */
    @Test
    void aSilentGameServerIsOnlyWaitedForOnce() throws IOException {
        try (ServerSocket silent = new ServerSocket(0, 10, InetAddress.getLoopbackAddress());
                RemoteGameServerLink waiting = new RemoteGameServerLink("127.0.0.1", silent.getLocalPort(), SECRET, clock)) {
            assertThat(waiting.online()).isFalse();

            long start = System.nanoTime();
            for (int i = 0; i < 20; i++) {
                assertThat(waiting.online()).isFalse();
                assertThat(waiting.admit(ACCOUNT)).isEmpty();
            }
            assertThat(Duration.ofNanos(System.nanoTime() - start)).isLessThan(Duration.ofSeconds(1));
        }
    }

    @Test
    void theWrongSecretOpensNothing() {
        gameServer.playing.add(ACCOUNT);

        try (RemoteGameServerLink stranger = new RemoteGameServerLink("127.0.0.1", endpoint.boundPort(), "guess", clock)) {
            assertThat(stranger.online()).isFalse();
            assertThat(stranger.admit(ACCOUNT)).isEmpty();
            assertThat(stranger.disconnect(ACCOUNT)).isFalse();
        }
        assertThat(gameServer.playing).containsExactly(ACCOUNT);
    }

    @Test
    void aSecretIsRequiredOnBothSides() {
        assertThatThrownBy(() -> new GameLinkEndpoint(gameServer, " ", "127.0.0.1", 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RemoteGameServerLink("127.0.0.1", 1, "", clock))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
