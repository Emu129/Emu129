package fr.emu129.network.transport;

import java.util.List;

/**
 * Masque ce qu'un paquet a de secret avant de l'écrire dans un journal : la clé de connexion et le mot de passe
 * (qui se retrouve avec elle), les tickets de jeu, la réponse secrète et les codes des maisons.
 */
public final class PacketSecrets {

    static final String MASK = "***";

    private static final char FIELD_SEPARATOR = '|';
    private static final char TICKET_SEPARATOR = ';';
    /** Adresse chiffrée du serveur de jeu : huit caractères pour l'IP, trois pour le port. */
    private static final int ENCRYPTED_ADDRESS_LENGTH = 11;
    private static final String ENCRYPTED_GAME_SERVER = "AXK";
    private static final String PLAIN_GAME_SERVER = "AYK";
    private static final String CHARACTER_DELETION = "AD";
    /** Mot de passe ou jeton de connexion, puis ticket de jeu : tout ce qui suit est secret. */
    private static final List<String> SECRET_FROM_CLIENT = List.of("#1", "AT");
    private static final String HOUSE_CODE = "KK";
    private static final String CONNECTION_KEY = "HC";

    private PacketSecrets() {
    }

    /** Un paquet reçu du client, sans ses secrets. */
    public static String maskReceived(String message) {
        for (String prefix : SECRET_FROM_CLIENT) {
            if (message.startsWith(prefix)) {
                return prefix + MASK;
            }
        }
        if (message.startsWith(CHARACTER_DELETION) || message.startsWith(HOUSE_CODE)) {
            return maskAfter(message, FIELD_SEPARATOR);
        }
        return message;
    }

    /** Un paquet envoyé au client, sans ses secrets. */
    static String maskSent(String message) {
        if (message.startsWith(CONNECTION_KEY)) {
            return CONNECTION_KEY + MASK;
        }
        if (message.startsWith(ENCRYPTED_GAME_SERVER)) {
            int ticketStart = Math.min(message.length(), ENCRYPTED_GAME_SERVER.length() + ENCRYPTED_ADDRESS_LENGTH);
            return message.substring(0, ticketStart) + MASK;
        }
        if (message.startsWith(PLAIN_GAME_SERVER)) {
            return maskAfter(message, TICKET_SEPARATOR);
        }
        return message;
    }

    private static String maskAfter(String message, char separator) {
        int index = message.indexOf(separator);
        return index < 0 ? message : message.substring(0, index + 1) + MASK;
    }
}
