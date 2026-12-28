package fr.emu129.bootstrap.config;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.time.Duration;
import java.util.List;
import java.util.function.BooleanSupplier;

import org.flywaydb.core.Flyway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * L'ordre entre les conteneurs quand une version change le schéma d'une base : les serveurs de jeu s'arrêtent, celui
 * qui en est chargé met la base à jour, puis les serveurs de jeu repartent. Dans un seul conteneur, le lanceur suit
 * déjà cet ordre et rien n'attend.
 */
final class SchemaUpdate {

    private static final Logger LOGGER = LoggerFactory.getLogger(SchemaUpdate.class);
    private static final Duration PERIOD = Duration.ofSeconds(1);
    private static final int CONNECT_TIMEOUT_MILLIS = 2000;

    private SchemaUpdate() {
    }

    /**
     * Un serveur de jeu de l'ancienne version ne doit pas enregistrer ses personnages dans le nouveau schéma. Une base
     * encore vide, celle d'un serveur qui ouvre, n'en a aucun : les serveurs déjà en ligne continuent.
     */
    static void apply(Flyway database, List<GameAddress> gameServers) {
        if (isPending(database) && database.info().applied().length > 0) {
            for (GameAddress gameServer : gameServers) {
                await("game server " + gameServer.host() + " to stop, before updating the databases",
                        () -> !answers(gameServer));
            }
        }
        database.migrate();
    }

    /** Pour ceux qui ne touchent pas au schéma. */
    static void awaitDone(Flyway database) {
        await("the databases to be updated", () -> !isPending(database));
    }

    private static boolean isPending(Flyway database) {
        return database.info().pending().length > 0;
    }

    private static boolean answers(GameAddress gameServer) {
        try (Socket link = new Socket()) {
            link.connect(new InetSocketAddress(gameServer.host(), gameServer.linkPort()), CONNECT_TIMEOUT_MILLIS);
            return true;
        } catch (IOException stopped) {
            return false;
        }
    }

    private static void await(String what, BooleanSupplier done) {
        boolean waited = false;
        while (!done.getAsBoolean()) {
            if (!waited) {
                LOGGER.info("Waiting for {}", what);
                waited = true;
            }
            try {
                Thread.sleep(PERIOD);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Interrupted while waiting for " + what, interrupted);
            }
        }
    }
}
