package fr.emu129.application.port.in.game;

public sealed interface SpeakResult {

    record Sent(int listeners) implements SpeakResult {
    }

    /** Message vide, trop long, ou joueur hors jeu. */
    record Rejected(String reason) implements SpeakResult {
    }

    /** Intercepté par un plugin. */
    record Vetoed(String reason) implements SpeakResult {
    }
}
