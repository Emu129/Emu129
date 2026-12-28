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
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;

import fr.emu129.bootstrap.config.ServerRole;

/**
 * Démarre un processus par serveur à partir du même jar, et les garde en vie : la connexion et le site d'un côté,
 * le jeu de l'autre. Les bases sont mises à jour avant, par un processus qui ne fait que ça.
 *
 * <p>Volontairement sans Spring : ce processus ne fait qu'attendre, il doit rester petit.
 */
public final class ServerLauncher {

    /** Docker laisse dix secondes avant de tuer tout le monde. */
    private static final Duration STOP_TIMEOUT = Duration.ofSeconds(25);
    private static final int SECRET_BYTES = 32;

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
        Path plan = Files.createTempFile("emu129-servers", ".txt");
        try {
            return run(java, plan);
        } finally {
            Files.deleteIfExists(plan);
        }
    }

    private int run(JavaCommand java, Path plan) throws InterruptedException, IOException {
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
        // Par l'environnement : la ligne de commande d'un processus se lit de partout.
        Map<String, String> secret = Map.of("EMU_NETWORK_LINKSECRET", newSecret());
        List<GameProcess> games = gameProcesses(Files.readAllLines(plan));
        keepAlive(new ServerProcess("login", java.server(ServerRole.LOGIN, List.of(
                "--emu.login.game-link-ports=" + ports(games, GameProcess::linkPort),
                "--emu.login.game-web-ports=" + ports(games, GameProcess::webPort)), secret)));
        games.forEach(game -> keepAlive(new ServerProcess(game.name(),
                java.server(ServerRole.GAME, game.settings(), game.environment(secret)))));
        stopped.await();
        return 0;
    }

    /** @param serverIds serveurs déclarés ; aucun : les réglages généraux décrivent le seul serveur */
    private static List<GameProcess> gameProcesses(List<String> serverIds) {
        List<String> ids = serverIds.isEmpty() ? List.of("") : serverIds;
        return ids.stream().map(id -> new GameProcess(id, freeLocalPort(), freeLocalPort())).toList();
    }

    private static String ports(List<GameProcess> games, ToIntFunction<GameProcess> port) {
        return games.stream().mapToInt(port).mapToObj(String::valueOf).collect(Collectors.joining(","));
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
