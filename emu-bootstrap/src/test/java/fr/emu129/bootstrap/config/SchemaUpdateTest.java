package fr.emu129.bootstrap.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SchemaUpdateTest {

    @TempDir
    private Path directory;

    private Flyway database;

    @BeforeEach
    void createDatabase() throws Exception {
        addMigration(1);
        database = Flyway.configure().dataSource("jdbc:sqlite:" + directory.resolve("save.db"), "", "")
                .locations("filesystem:" + directory).load();
    }

    private void addMigration(int version) throws Exception {
        Files.writeString(directory.resolve("V" + version + "__step.sql"),
                "CREATE TABLE step" + version + " (id INT);");
    }

    @Test
    void theUpdateWaitsForARunningGameServer() throws Exception {
        database.migrate();
        addMigration(2);
        CompletableFuture<Void> update;
        try (ServerSocket link = new ServerSocket(0, 5, InetAddress.getLoopbackAddress())) {
            update = CompletableFuture.runAsync(() -> SchemaUpdate.apply(database, List.of(address(link))));
            assertStillWaiting(update);
            assertThat(database.info().applied()).hasSize(1);
        }
        update.get(20, TimeUnit.SECONDS);
        assertThat(database.info().applied()).hasSize(2);
    }

    @Test
    void theEmptyDatabaseOfANewServerLeavesTheOthersRunning() throws Exception {
        try (ServerSocket link = new ServerSocket(0, 5, InetAddress.getLoopbackAddress())) {
            CompletableFuture.runAsync(() -> SchemaUpdate.apply(database, List.of(address(link))))
                    .get(20, TimeUnit.SECONDS);
        }
        assertThat(database.info().applied()).hasSize(1);
    }

    @Test
    void anUpToDateDatabaseLeavesTheGameServerAlone() throws Exception {
        SchemaUpdate.apply(database, List.of(new GameAddress("no-such-container.invalid", 1, 1)));
        try (ServerSocket link = new ServerSocket(0, 5, InetAddress.getLoopbackAddress())) {
            CompletableFuture.runAsync(() -> SchemaUpdate.apply(database, List.of(address(link))))
                    .get(20, TimeUnit.SECONDS);
        }
    }

    @Test
    void aServerStartsOnceTheDatabaseIsUpdated() throws Exception {
        CompletableFuture<Void> start = CompletableFuture.runAsync(() -> SchemaUpdate.awaitDone(database));
        assertStillWaiting(start);
        database.migrate();
        start.get(20, TimeUnit.SECONDS);
        // la version suivante fait attendre de nouveau
        addMigration(2);
        assertStillWaiting(CompletableFuture.runAsync(() -> SchemaUpdate.awaitDone(database)));
        database.migrate();
    }

    private static void assertStillWaiting(CompletableFuture<Void> work) {
        assertThatThrownBy(() -> work.get(1500, TimeUnit.MILLISECONDS)).isInstanceOf(TimeoutException.class);
    }

    private static GameAddress address(ServerSocket link) {
        return new GameAddress(link.getInetAddress().getHostAddress(), link.getLocalPort(), 1);
    }
}
