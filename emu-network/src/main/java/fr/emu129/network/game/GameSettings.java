package fr.emu129.network.game;

import java.time.Clock;
import java.util.Objects;

/**
 * Réglages du serveur de jeu.
 *
 * @param welcomeMessage message affiché à l'entrée en jeu ; vide pour ne rien afficher
 * @param welcomeColor   couleur du message, RGB hexadécimal sans #
 * @param clock          horloge du serveur, dans le fuseau que voient les joueurs
 */
public record GameSettings(int serverId, long subscriptionMillis, String welcomeMessage, String welcomeColor,
                           Clock clock) {

    public GameSettings {
        Objects.requireNonNull(welcomeMessage, "welcomeMessage");
        Objects.requireNonNull(welcomeColor, "welcomeColor");
        Objects.requireNonNull(clock, "clock");
    }
}
