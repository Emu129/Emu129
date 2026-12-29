package fr.emu129.bootstrap;

import java.io.IOException;
import java.net.ServerSocket;
import java.util.concurrent.ThreadLocalRandom;

/** Les ports des serveurs que les tests lancent. */
public final class TestPorts {

    /**
     * Sous 32768, le début de la plage où Linux prend le port d'une connexion sortante : une connexion à la base pourrait
     * sinon occuper celui d'un serveur qui redémarre.
     */
    private static final int FIRST = 20_000;
    private static final int LAST = 32_000;
    private static final int ATTEMPTS = 100;

    private TestPorts() {
    }

    public static int free() throws IOException {
        IOException refused = null;
        for (int attempt = 0; attempt < ATTEMPTS; attempt++) {
            try (ServerSocket socket = new ServerSocket(ThreadLocalRandom.current().nextInt(FIRST, LAST))) {
                return socket.getLocalPort();
            } catch (IOException taken) {
                refused = taken;
            }
        }
        throw refused;
    }
}
