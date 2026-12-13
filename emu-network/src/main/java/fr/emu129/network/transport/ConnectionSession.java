package fr.emu129.network.transport;

/** Logique d'une connexion, indépendante de Netty. Une instance par client. */
public interface ConnectionSession {

    void onConnected();

    void onMessage(String rawMessage);

    default void onDisconnected() {
    }
}
