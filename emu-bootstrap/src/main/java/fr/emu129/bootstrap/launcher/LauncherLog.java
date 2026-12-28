package fr.emu129.bootstrap.launcher;

import java.io.PrintStream;

/** Sortie du conteneur : les lignes du lanceur et celles de chaque serveur, précédées de son nom. */
final class LauncherLog {

    private static final PrintStream OUTPUT = System.out;

    private LauncherLog() {
    }

    static void write(String message) {
        relay("launcher", message);
    }

    static void relay(String server, String line) {
        OUTPUT.println("[" + server + "] " + line);
    }
}
