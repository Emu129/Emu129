package fr.emu129.bootstrap.launcher;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

/** Un serveur et le processus qui le tient en ce moment. */
final class ServerProcess {

    private final String name;
    private final ProcessBuilder command;
    private volatile Process process;

    ServerProcess(String name, ProcessBuilder command) {
        this.name = name;
        this.command = command;
    }

    String name() {
        return name;
    }

    void start() {
        try {
            process = command.start();
        } catch (IOException failure) {
            throw new UncheckedIOException("Cannot start the " + name + " process", failure);
        }
        Process started = process;
        LauncherLog.write(name + " started (process " + started.pid() + ")");
        Thread.ofPlatform().name(name + "-log").start(() -> relayOutput(started));
    }

    int waitFor() throws InterruptedException {
        return process.waitFor();
    }

    void requestStop() {
        // Process.destroy fermerait aussi la sortie : on perdrait ce que le serveur dit en s'arrêtant.
        process.toHandle().destroy();
    }

    /** Coupe le processus s'il n'a pas fini dans ce délai. */
    void awaitStop(Duration timeout) {
        try {
            if (!process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS)) {
                LauncherLog.write(name + " did not stop in time, killed");
                process.destroyForcibly();
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    private void relayOutput(Process source) {
        try (BufferedReader lines = source.inputReader(StandardCharsets.UTF_8)) {
            lines.lines().forEach(line -> LauncherLog.relay(name, line));
        } catch (IOException | UncheckedIOException closed) {
            LauncherLog.write(name + " output closed: " + closed.getMessage());
        }
    }
}
