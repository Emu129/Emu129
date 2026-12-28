package fr.emu129.network.transport;

import java.net.InetAddress;
import java.util.Optional;

/**
 * Première ligne d'un relais, avant les messages du client : « PROXY TCP4 adresse-du-joueur … », le protocole PROXY v1.
 * Le client 1.29 n'envoie jamais rien de tel.
 */
final class RelayAnnouncement {

    private static final String PREFIX = "PROXY ";
    private static final int PLAYER_ADDRESS = 2;

    private RelayAnnouncement() {
    }

    static boolean matches(String message) {
        return message.startsWith(PREFIX);
    }

    /** @return vide si le relais ne connaît pas l'adresse du joueur, ou si la ligne est illisible */
    static Optional<InetAddress> playerAddress(String message) {
        String[] fields = message.split(" ");
        if (fields.length <= PLAYER_ADDRESS) {
            return Optional.empty();
        }
        try {
            return Optional.of(InetAddress.ofLiteral(fields[PLAYER_ADDRESS]));
        } catch (IllegalArgumentException malformed) {
            return Optional.empty();
        }
    }
}
