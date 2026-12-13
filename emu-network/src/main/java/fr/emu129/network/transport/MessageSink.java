package fr.emu129.network.transport;

import fr.emu129.protocol.outgoing.ServerMessage;

/** Ce qu'une session peut faire de sa connexion : envoyer, ou fermer. */
public interface MessageSink {

    void send(ServerMessage message);

    /** Envoie un dernier message puis ferme la connexion. */
    void sendAndClose(ServerMessage message);

    void close();

    String remoteAddress();
}
