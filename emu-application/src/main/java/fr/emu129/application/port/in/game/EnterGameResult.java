package fr.emu129.application.port.in.game;

public sealed interface EnterGameResult {

    record Entered(GameEntry entry) implements EnterGameResult {
    }

    /** La carte du personnage n'existe pas dans la base monde (carte retirée du contenu ?). */
    record MapNotFound(int mapId) implements EnterGameResult {
    }
}
