package fr.emu129.bootstrap.launcher;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import fr.emu129.bootstrap.config.GameAddress;
import fr.emu129.bootstrap.config.ServerRole;

/**
 * Démarre un processus par serveur à partir du même jar, et les garde en vie : la connexion et le site d'un côté,
 * le jeu de l'autre. Les bases sont mises à jour avant, par un processus qui ne fait que ça.
 *
 * <p>{@code emu.role} (variable {@code EMU_ROLE}) réserve le conteneur à la connexion, qui met aussi les bases à jour,
 * ou à un serveur de jeu. Par défaut, il les tient tous.
 *
 * <p>Volontairement sans Spring : ce processus ne fait qu'attendre, il doit rester petit.
 */
public final class ServerLauncher {

    /** Docker laisse dix secondes avant de tuer tout le monde. */
    private static final Duration STOP_TIMEOUT = Duration.ofSeconds(25);
    private static final int SECRET_BYTES = 32;
    private static final String SECRET = "EMU_NETWORK_LINKSECRET";
    private static final int WRONG_SETTINGS = 2;

    private final List<ServerProcess> running = new ArrayList<>();
    private final CountDownLatch stopped = new CountDownLatch(1);
    private boolean stopping;

    private ServerLauncher() {
    }

    /**
     * Ne rend la main qu'à l'arrêt.
     *
     * @param arguments réglages donnés à chaque serveur
     * @return code de sortie du lanceur
     */
    public static int launch(List<String> arguments) throws InterruptedException, IOException {
        ServerLauncher launcher = new ServerLauncher();
        Runtime.getRuntime().addShutdownHook(new Thread(launcher::stop, "launcher-stop"));
        return launcher.run(new JavaCommand(arguments, System.getenv()));
    }

    private int run(JavaCommand java) throws InterruptedException, IOException {
        String role = java.setting(ServerRole.PROPERTY, "all").toLowerCase(Locale.ROOT);
        if (!role.equals("all") && java.setting("emu.network.link-secret", "").isBlank()) {
            LauncherLog.write(SECRET + " is missing: the login and game containers need the same one");
            return WRONG_SETTINGS;
        }
        return switch (role) {
            case "all" -> updateThenRun(java, plan -> startAll(java, plan));
            case "login" -> updateThenRun(java, plan -> keepAlive(
                    new ServerProcess("login", java.server(ServerRole.LOGIN, List.of(), Map.of()))));
            case "game" -> runGame(java, GameProcess.alone(java.setting("emu.server-id", "")));
            default -> {
                LauncherLog.write("Unknown EMU_ROLE '" + role + "': all, login or game");
                yield WRONG_SETTINGS;
            }
        };
    }

    /** Les bases sont mises à jour par le conteneur de la connexion : le serveur de jeu l'attend. */
    private int runGame(JavaCommand java, GameProcess game) throws InterruptedException {
        keepAlive(java, game, Map.of());
        stopped.await();
        return 0;
    }

    private int updateThenRun(JavaCommand java, Consumer<List<String>> servers)
            throws InterruptedException, IOException {
        Path plan = Files.createTempFile("emu129-servers", ".txt");
        try {
            return updateThenRun(java, plan, servers);
        } finally {
            Files.deleteIfExists(plan);
        }
    }

    private int updateThenRun(JavaCommand java, Path plan, Consumer<List<String>> servers)
            throws InterruptedException, IOException {
        ServerProcess migration = new ServerProcess("migration", java.server(ServerRole.MIGRATION,
                List.of("--spring.main.web-application-type=none", "--emu.launch-plan=" + plan), Map.of()));
        if (!start(migration)) {
            return 0;
        }
        int migrated = migration.waitFor();
        if (migrated != 0) {
            LauncherLog.write("database migration failed (exit code " + migrated + "), nothing started");
            return migrated;
        }
        servers.accept(Files.readAllLines(plan));
        stopped.await();
        return 0;
    }

    /** @param serverIds serveurs déclarés ; aucun : les réglages généraux décrivent le seul serveur */
    private void startAll(JavaCommand java, List<String> serverIds) {
        // Par l'environnement : la ligne de commande d'un processus se lit de partout.
        Map<String, String> secret = Map.of(SECRET, newSecret());
        Map<String, GameAddress> games = new LinkedHashMap<>();
        (serverIds.isEmpty() ? List.of("") : serverIds).forEach(id -> games.put(id, freeLocalAddress()));
        String addresses = games.values().stream().map(GameAddress::toString).collect(Collectors.joining(","));
        keepAlive(new ServerProcess("login",
                java.server(ServerRole.LOGIN, List.of("--emu.login.game-addresses=" + addresses), secret)));
        games.forEach((id, address) -> keepAlive(java, GameProcess.beside(id, address), secret));
    }

    private void keepAlive(JavaCommand java, GameProcess game, Map<String, String> secret) {
        keepAlive(new ServerProcess(game.name(),
                java.server(ServerRole.GAME, game.settings(), game.environment(secret))));
    }

    private void keepAlive(ServerProcess server) {
        Thread.ofPlatform().name(server.name()).start(() -> {
            RestartDelay delay = new RestartDelay();
            try {
                while (start(server)) {
                    long start = System.nanoTime();
                    int exitCode = server.waitFor();
                    Duration pause = delay.after(Duration.ofNanos(System.nanoTime() - start));
                    if (isStopping()) {
                        return;
                    }
                    LauncherLog.write(server.name() + " stopped (exit code " + exitCode + "), restarting in "
                            + pause.toSeconds() + " s");
                    Thread.sleep(pause);
                }
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            }
        });
    }

    /** @return faux si l'arrêt est demandé : plus rien ne démarre */
    private synchronized boolean start(ServerProcess server) {
        if (stopping) {
            return false;
        }
        server.start();
        if (!running.contains(server)) {
            running.add(server);
        }
        return true;
    }

    private synchronized boolean isStopping() {
        return stopping;
    }

    /** Demande à tous de s'arrêter en même temps : le jeu sauvegarde ses personnages pendant ce délai. */
    private void stop() {
        List<ServerProcess> servers;
        synchronized (this) {
            stopping = true;
            servers = List.copyOf(running);
        }
        servers.forEach(ServerProcess::requestStop);
        long deadline = System.nanoTime() + STOP_TIMEOUT.toNanos();
        for (ServerProcess server : servers) {
            server.awaitStop(Duration.ofNanos(deadline - System.nanoTime()));
        }
        stopped.countDown();
    }

    private static GameAddress freeLocalAddress() {
        return new GameAddress(InetAddress.getLoopbackAddress().getHostAddress(), freeLocalPort(), freeLocalPort());
    }

    private static int freeLocalPort() {
        try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            return socket.getLocalPort();
        } catch (IOException failure) {
            throw new UncheckedIOException("No local port left for the servers to talk to each other", failure);
        }
    }

    private static String newSecret() {
        byte[] secret = new byte[SECRET_BYTES];
        new SecureRandom().nextBytes(secret);
        return HexFormat.of().formatHex(secret);
    }
}
