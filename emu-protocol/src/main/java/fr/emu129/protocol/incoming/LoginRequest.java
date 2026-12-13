package fr.emu129.protocol.incoming;

/** Messages du serveur de connexion, une fois le compte identifié. */
public sealed interface LoginRequest extends ClientMessage {

    /** Af : position dans la file d'attente. */
    record QueueStatus() implements LoginRequest {
    }

    /** Ax : nombre de personnages par serveur (aussi AF, recherche d'ami). */
    record ServerCharacterCounts() implements LoginRequest {
    }

    /** AX : choix du serveur de jeu. */
    record ServerSelection(int serverId) implements LoginRequest {
    }
}
