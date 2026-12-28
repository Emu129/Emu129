package fr.emu129.network.login;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import fr.emu129.application.port.out.GameServers;
import fr.emu129.protocol.outgoing.LoginResponse;

/**
 * Surveille les serveurs de jeu des autres processus : quand l'un s'arrête ou revient, ceux qui sont devant la liste
 * la reçoivent à jour, sans avoir à se reconnecter.
 */
public final class ServerStatusWatch implements AutoCloseable {

    private static final Logger LOGGER = LoggerFactory.getLogger(ServerStatusWatch.class);

    private final GameServers gameServers;
    private final LoginConnections connections;
    private final ScheduledExecutorService timer = Executors.newSingleThreadScheduledExecutor(
            Thread.ofPlatform().daemon().name("server-status").factory());
    private LoginResponse.ServerList known;

    public ServerStatusWatch(GameServers gameServers, LoginConnections connections) {
        this.gameServers = Objects.requireNonNull(gameServers, "gameServers");
        this.connections = Objects.requireNonNull(connections, "connections");
    }

    public void start(Duration period) {
        timer.scheduleWithFixedDelay(this::checkSafely, 0, period.toMillis(), TimeUnit.MILLISECONDS);
    }

    /** Une exception arrêterait la surveillance pour de bon. */
    private void checkSafely() {
        try {
            check();
        } catch (RuntimeException failure) {
            LOGGER.warn("Cannot check the game servers", failure);
        }
    }

    void check() {
        LoginResponse.ServerList current = ServerListing.of(gameServers);
        if (known != null && !known.equals(current)) {
            connections.broadcast(current);
        }
        known = current;
    }

    @Override
    public void close() {
        timer.shutdownNow();
    }
}
