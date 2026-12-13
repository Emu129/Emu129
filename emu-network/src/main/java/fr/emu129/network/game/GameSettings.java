package fr.emu129.network.game;

import java.util.Objects;

/**
 * Réglages du serveur de jeu.
 *
 * @param welcomeMessage message affiché à l'entrée en jeu ; vide pour ne rien afficher
 * @param welcomeColor   couleur du message, RGB hexadécimal sans #
 */
public record GameSettings(int serverId, long subscriptionMillis, String welcomeMessage, String welcomeColor) {

    public GameSettings {
        Objects.requireNonNull(welcomeMessage, "welcomeMessage");
        Objects.requireNonNull(welcomeColor, "welcomeColor");
    }

    public GameSettings(int serverId, long subscriptionMillis) {
        this(serverId, subscriptionMillis, "", "000000");
    }
}
