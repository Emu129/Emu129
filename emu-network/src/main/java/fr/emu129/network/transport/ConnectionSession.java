package fr.emu129.network.transport;

import java.util.Optional;

/** Logique d'une connexion, indépendante de Netty. Une instance par client. */
public interface ConnectionSession {

    void onConnected();

    void onMessage(String rawMessage);

    default void onDisconnected() {
    }

    /** Qui est connecté, pour les journaux ; vide tant que personne ne s'est identifié. */
    default Optional<String> player() {
        return Optional.empty();
    }
}
