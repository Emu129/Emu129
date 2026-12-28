package fr.emu129.network.transport;

import java.time.Duration;
import java.util.Objects;

/**
 * @param maxFrameLength taille maximale d'un message reçu, au-delà la connexion est coupée
 * @param idleTimeout    durée sans message après laquelle la connexion est fermée
 * @param trustedRelays  relais crus quand ils annoncent l'adresse du joueur
 */
public record TcpServerSettings(String name, String bindAddress, int port, int maxFrameLength, Duration idleTimeout,
                                TrustedRelays trustedRelays) {

    /** Sans relais : chaque joueur se connecte lui-même. */
    public TcpServerSettings(String name, String bindAddress, int port, int maxFrameLength, Duration idleTimeout) {
        this(name, bindAddress, port, maxFrameLength, idleTimeout, TrustedRelays.NONE);
    }

    public TcpServerSettings {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(bindAddress, "bindAddress");
        Objects.requireNonNull(idleTimeout, "idleTimeout");
        Objects.requireNonNull(trustedRelays, "trustedRelays");
        if (port < 0 || port > 0xFFFF) {
            throw new IllegalArgumentException("Invalid port: " + port);
        }
        if (maxFrameLength <= 0) {
            throw new IllegalArgumentException("Max frame length must be positive");
        }
    }
}
