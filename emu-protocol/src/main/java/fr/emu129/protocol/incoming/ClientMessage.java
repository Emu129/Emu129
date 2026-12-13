package fr.emu129.protocol.incoming;

/** Un message reçu du client, déjà découpé et typé. */
public sealed interface ClientMessage permits LoginRequest, GameRequest, ClientMessage.Unknown, ClientMessage.Malformed {

    /** Préfixe que le serveur ne gère pas encore. */
    record Unknown(String raw) implements ClientMessage {
    }

    /** Préfixe connu mais contenu invalide. */
    record Malformed(String raw, String reason) implements ClientMessage {
    }
}
