package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.fail;

import java.io.IOException;
import java.net.SocketException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import fr.emu129.bootstrap.Emu129Application;
import fr.emu129.bootstrap.TestPorts;
import fr.emu129.protocol.codec.AddressCipher;

/**
 * Le lanceur de l'image Docker, avec de vrais processus : la connexion d'un côté, le jeu de l'autre, dans un ou deux
 * conteneurs.
 */
@Tag("e2e")
class LauncherTest {

    private static final Duration PATIENCE = Duration.ofSeconds(120);
    private static final String ONLINE = "AH4007;1;110;1";
    private static final String OFFLINE = "AH4007;0;110;1";
    private static final String CHARACTER = "Rescape";
    /** Une sauvegarde à part : les autres tests partagent celle du compte admin. */
    private static final String SCHEMA = "launcher";
    private static final String COMMON_SCHEMA = "launcher_common";
    private static final String OTHER_SCHEMA = "launcher_other";

    @TempDir
    private Path directory;

    private int loginPort;
    private int gamePort;
    private int webPort;
    private Process launcher;
    private Process gameContainer;

    @BeforeEach
    void prepare() throws IOException {
        loginPort = TestPorts.free();
        gamePort = TestPorts.free();
        webPort = TestPorts.free();
        if (EndToEndTest.onPostgresql()) {
            dropSchemas();
            EndToEndTest.database("test.db").execute("CREATE SCHEMA " + SCHEMA);
        }
    }

    @AfterEach
    void stopEverything() throws InterruptedException {
        if (gameContainer != null) {
            stop(gameContainer);
        }
        if (launcher != null) {
            stop();
        }
        if (EndToEndTest.onPostgresql()) {
            dropSchemas();
        }
    }

    private static void dropSchemas() {
        for (String schema : List.of(SCHEMA, COMMON_SCHEMA, OTHER_SCHEMA)) {
            EndToEndTest.database("test.db").execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
        }
    }

    @Test
    void theLoginServerOutlivesTheGameServerAndCharactersAreSaved() throws Exception {
        launch();
        waitForGameServer(ONLINE);
        assertThat(get("/api/encyclopedia/filters")).isEqualTo(200);

        try (FakeClient game = joinGame()) {
            game.send("AV");
            game.send("AL");
            EndToEndTest.readUntilPrefix(game, "ALK");
            String id = EndToEndTest.createCharacter(game, CHARACTER + "|8|0|-1|-1|-1");
            assertThat(enterMap(game, id)).startsWith("GDM|7411|");
            game.send("GI");
            EndToEndTest.readUntilPrefix(game, "GDK");
            game.send("GA001chi");
            EndToEndTest.readUntilPrefix(game, "GA0;1;" + id);
            game.send("GKK0");
            assertThat(EndToEndTest.readUntilPrefix(game, "GDM")).startsWith("GDM|7412|");

            server("game").destroyForcibly();
            waitForClosing(game);
        }
        ProcessHandle login = server("login");
        assertThat(serverList()).isEqualTo(OFFLINE);
        assertThat(get("/api/encyclopedia/filters")).isEqualTo(503);

        waitForGameServer(ONLINE);
        assertThat(server("login")).isEqualTo(login);

        try (FakeClient game = joinGame()) {
            assertThat(enterMap(game, savedCharacter(game))).startsWith("GDM|7412|");
            stop();
            waitForClosing(game);
        }
        assertThat(login.isAlive()).isFalse();
        assertThat(output()).contains("[login] ", "[game] ", "[launcher] game stopped (exit code 137), restarting in 1 s")
                .doesNotContain("killed", "SQLITE_BUSY", "output closed");
        assertThat(directory.resolve("logs/packets.log")).isNotEmptyFile();
        assertThat(directory.resolve("logs/packets-login.log")).isNotEmptyFile();
    }

    /** La commande du maître du jeu arrête le jeu proprement ; le lanceur le relance, et la connexion reste ouverte. */
    @Test
    void aGameMasterRestartsTheGameServer() throws Exception {
        launch();
        waitForGameServer(ONLINE);
        ProcessHandle login = server("login");
        ProcessHandle game = server("game");
        try (FakeClient master = joinGame()) {
            master.send("AV");
            master.send("AL");
            EndToEndTest.readUntilPrefix(master, "ALK");
            enterMap(master, EndToEndTest.createCharacter(master, CHARACTER + "|8|0|-1|-1|-1"));
            master.send("BAREBOOT 1");
            assertThat(EndToEndTest.readUntilPrefix(master, "cs"))
                    .contains("Pour des raisons de maintenance, le serveur redémarrera dans 1 seconde.");
            waitForClosing(master);
        }
        waitForOutput("output.txt", "[launcher] game stopped (exit code 0), restarting in 1 s");
        waitForGameServer(ONLINE);
        assertThat(server("login")).isEqualTo(login);
        assertThat(server("game")).isNotEqualTo(game);
        try (FakeClient master = joinGame()) {
            assertThat(savedCharacter(master)).isNotBlank();
        }
    }

    @Test
    void eachDeclaredServerHasItsOwnProcess() throws Exception {
        int otherPort = TestPorts.free();
        launch("--emu.servers[0].id=4007",
                "--emu.servers[0].port=" + gamePort,
                "--emu.servers[1].id=22",
                "--emu.servers[1].port=" + otherPort,
                EndToEndTest.onPostgresql()
                        ? "--emu.servers[1].save.schema=" + OTHER_SCHEMA
                        : "--emu.servers[1].save.url=jdbc:sqlite:./data/other.db");
        waitForGameServer("AH4007;1;110;1|22;1;110;1");
        for (String server : List.of("4007", "22")) {
            try (FakeClient game = joinGame(server, server.equals("22") ? otherPort : gamePort)) {
                game.send("AV");
                game.send("AL");
                assertThat(EndToEndTest.readUntilPrefix(game, "ALK")).doesNotContain(CHARACTER);
                EndToEndTest.createCharacter(game, CHARACTER + "|8|0|-1|-1|-1");
            }
        }
        try (FakeClient login = logIn()) {
            login.send("Ax");
            assertThat(EndToEndTest.readUntilPrefix(login, "AxK")).endsWith("|4007,1|22,1");

            // Devant la liste, le joueur voit le serveur s'arrêter puis revenir.
            server("game-22").destroyForcibly();
            assertThat(EndToEndTest.readUntilPrefix(login, "AH")).isEqualTo("AH4007;1;110;1|22;0;110;1");
        }
        waitForGameServer("AH4007;1;110;1|22;1;110;1");
        stop();
        assertThat(output()).contains("[game-4007] ", "[game-22] ").doesNotContain("SQLITE_BUSY");
        assertThat(directory.resolve("logs/packets-22.log")).isNotEmptyFile();
    }

    /** Un lanceur par conteneur : la connexion met les bases à jour, le jeu l'attend puis vit sa vie. */
    @Test
    void theLoginAndTheGameRunInTwoContainers() throws Exception {
        int linkPort = TestPorts.free();
        int gameWebPort = TestPorts.free();
        String[] game = {"--emu.role=game", "--emu.game.link-port=" + linkPort};
        gameContainer = start("game.txt", gameWebPort, game);
        waitForOutput("game.txt", "Waiting for the login server to update the accounts");

        launch("--emu.role=login", "--emu.login.game-addresses=localhost:" + linkPort + ":" + gameWebPort);
        waitForGameServer(ONLINE);
        assertThat(get("/api/encyclopedia/filters")).isEqualTo(200);
        try (FakeClient player = joinGame()) {
            player.send("AV");
            player.send("AL");
            EndToEndTest.readUntilPrefix(player, "ALK");
            EndToEndTest.createCharacter(player, CHARACTER + "|8|0|-1|-1|-1");
            stop(gameContainer);
            waitForClosing(player);
        }
        assertThat(serverList()).isEqualTo(OFFLINE);

        gameContainer = start("game.txt", gameWebPort, game);
        waitForGameServer(ONLINE);
        try (FakeClient player = joinGame()) {
            assertThat(savedCharacter(player)).isNotBlank();
        }
        assertThat(output()).contains("[migration] ", "[login] ")
                .doesNotContain("[game] ", "restarting", "SQLITE_BUSY");
        assertThat(output("game.txt")).contains("[game] ")
                .doesNotContain("[migration] ", "[login] ", "restarting", "SQLITE_BUSY");
    }

    @Test
    void separateContainersNeedACommonSecret() throws Exception {
        launcher = process("output.txt", webPort, Map.of(), "--emu.role=game").start();
        assertThat(launcher.waitFor(PATIENCE.toSeconds(), TimeUnit.SECONDS)).isTrue();
        assertThat(launcher.exitValue()).isEqualTo(2);
        assertThat(output()).contains("EMU_NETWORK_LINKSECRET is missing").doesNotContain("started");
    }

    @Test
    void nothingStartsWhenTheDatabasesCannotBeUpdated() throws Exception {
        launch("--emu.world.database.url=jdbc:sqlite:" + directory.resolve("missing/world.db"));
        assertThat(launcher.waitFor(PATIENCE.toSeconds(), TimeUnit.SECONDS)).isTrue();
        assertThat(launcher.exitValue()).isEqualTo(1);
        assertThat(output()).contains("[launcher] database migration failed").doesNotContain("login started");
    }

    private void launch(String... settings) throws IOException {
        launcher = start("output.txt", webPort, settings);
    }

    private Process start(String output, int httpPort, String... settings) throws IOException {
        return process(output, httpPort, Map.of("EMU_NETWORK_LINKSECRET", "test-launcher"), settings).start();
    }

    private ProcessBuilder process(String output, int httpPort, Map<String, String> environment,
                                   String... settings) {
        List<String> command = new ArrayList<>(List.of(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp", System.getProperty("java.class.path"), Emu129Application.class.getName(), "launch",
                "--emu.login.port=" + loginPort,
                "--emu.game.port=" + gamePort,
                "--server.port=" + httpPort,
                "--emu.characters.max-per-account=20",
                "--emu.characters.start-map-id=7411",
                "--emu.characters.start-cell-id=311"));
        command.addAll(List.of(settings));
        ProcessBuilder process = new ProcessBuilder(command).directory(directory.toFile())
                .redirectErrorStream(true).redirectOutput(directory.resolve(output).toFile());
        process.environment().putAll(environment);
        // Les journaux de ces processus restent dans leur dossier.
        process.environment().remove("EMU_LOG_DIR");
        String postgresql = System.getenv("EMU_TEST_POSTGRESQL_URL");
        if (postgresql != null) {
            process.environment().put("SPRING_DATASOURCE_URL", postgresql + "/emu129?currentSchema=" + SCHEMA);
            process.environment().put("EMU_LOGIN_DATABASE_SCHEMA", COMMON_SCHEMA);
            process.environment().put("EMU_WORLD_DATABASE_URL", postgresql + "/emu129_world");
        }
        return process;
    }

    private void stop() throws InterruptedException {
        stop(launcher);
    }

    private static void stop(Process container) throws InterruptedException {
        container.destroy();
        assertThat(container.waitFor(30, TimeUnit.SECONDS)).isTrue();
    }

    private String output() throws IOException {
        return output("output.txt");
    }

    private String output(String file) throws IOException {
        return Files.readString(directory.resolve(file));
    }

    private void waitForOutput(String file, String wanted) throws Exception {
        long deadline = System.nanoTime() + PATIENCE.toNanos();
        while (!output(file).contains(wanted)) {
            assertThat(System.nanoTime()).as(output(file)).isLessThan(deadline);
            Thread.sleep(200);
        }
    }

    /** Le dernier processus que le lanceur dit avoir démarré pour ce serveur. */
    private ProcessHandle server(String name) throws IOException {
        long process = Pattern.compile("\\[launcher] " + name + " started \\(process (\\d+)\\)").matcher(output())
                .results().mapToLong(started -> Long.parseLong(started.group(1))).reduce((older, last) -> last)
                .orElseThrow();
        return ProcessHandle.of(process).orElseThrow();
    }

    private void waitForGameServer(String wanted) throws Exception {
        long deadline = System.nanoTime() + PATIENCE.toNanos();
        String seen = "nothing";
        while (System.nanoTime() < deadline) {
            try {
                seen = serverList();
                if (seen.equals(wanted)) {
                    return;
                }
            } catch (IOException notYet) {
                seen = notYet.toString();
            }
            assertThat(launcher.isAlive()).as(output()).isTrue();
            Thread.sleep(500);
        }
        String game = gameContainer == null ? "" : "\nGame container:\n" + output("game.txt");
        fail("Last seen: " + seen + "\n" + output() + game);
    }

    /** Ce qu'un joueur voit du serveur de jeu depuis l'écran de connexion. */
    private String serverList() throws Exception {
        try (FakeClient login = logIn()) {
            return EndToEndTest.readUntilPrefix(login, "AH");
        }
    }

    private FakeClient logIn() throws Exception {
        FakeClient login = new FakeClient(loginPort);
        String answer = EndToEndTest.sendCredentials(login, "admin");
        if (answer.equals("AlEd")) {
            // La connexion précédente du compte n'était pas encore fermée côté serveur.
            login.close();
            return logIn();
        }
        assertThat(answer).isEqualTo("AdAdmin");
        return login;
    }

    private FakeClient joinGame() throws Exception {
        return joinGame("4007", gamePort);
    }

    private FakeClient joinGame(String server, int port) throws Exception {
        String ticket;
        try (FakeClient login = logIn()) {
            login.send("AX" + server);
            String address = EndToEndTest.readUntilPrefix(login, "AXK");
            assertThat(AddressCipher.decryptPort(address.substring(11, 14))).isEqualTo(port);
            ticket = address.substring(14);
        }
        FakeClient game = new FakeClient(port);
        assertThat(game.read()).isEqualTo("HG");
        game.send("AT" + ticket);
        assertThat(game.read()).isEqualTo("ATK0");
        return game;
    }

    private static String savedCharacter(FakeClient game) throws Exception {
        game.send("AL");
        for (String entry : EndToEndTest.readUntilPrefix(game, "ALK").split("\\|")) {
            String[] fields = entry.split(";");
            if (fields.length > 1 && fields[1].equals(CHARACTER)) {
                return fields[0];
            }
        }
        return fail("The character is lost");
    }

    private static String enterMap(FakeClient game, String id) throws Exception {
        game.send("AS" + id);
        EndToEndTest.readUntilPrefix(game, "ASK");
        game.send("GC1");
        return EndToEndTest.readUntilPrefix(game, "GDM");
    }

    /** Passe les derniers messages ; un serveur qui garde la connexion fait échouer le test après cinq secondes. */
    private static void waitForClosing(FakeClient game) throws IOException {
        boolean closed = false;
        while (!closed) {
            try {
                closed = game.isClosedByServer();
            } catch (SocketException reset) {
                closed = true;
            }
        }
    }

    private int get(String path) throws Exception {
        try (HttpClient site = HttpClient.newHttpClient()) {
            return site.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + webPort + path)).build(),
                    HttpResponse.BodyHandlers.discarding()).statusCode();
        }
    }
}
