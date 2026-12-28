package fr.emu129.bootstrap.config;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Où le serveur de connexion trouve un serveur de jeu qui tourne ailleurs.
 *
 * @param host     machine ou conteneur
 * @param linkPort port du lien ({@code emu.game.link-port})
 * @param webPort  port HTTP, où partent ses pages du site
 */
public record GameAddress(String host, int linkPort, int webPort) {

    /** Ports d'un conteneur de l'image Docker ({@code docker/application.yml}). */
    private static final int CONTAINER_LINK_PORT = 5600;
    private static final int CONTAINER_WEB_PORT = 8080;

    private static final Pattern FORMAT = Pattern.compile("([A-Za-z0-9._-]+)(?::(\\d{1,5}):(\\d{1,5}))?");

    /** « hôte » ou « hôte:port du lien:port HTTP ». Spring appelle cette méthode pour lire le réglage. */
    public static GameAddress valueOf(String text) {
        Matcher parts = FORMAT.matcher(text.strip());
        if (!parts.matches()) {
            throw new IllegalArgumentException("Not a game server address (host or host:link port:web port): " + text);
        }
        return parts.group(2) == null
                ? new GameAddress(parts.group(1), CONTAINER_LINK_PORT, CONTAINER_WEB_PORT)
                : new GameAddress(parts.group(1), Integer.parseInt(parts.group(2)), Integer.parseInt(parts.group(3)));
    }

    /** La forme que relit {@link #valueOf}. */
    @Override
    public String toString() {
        return host + ':' + linkPort + ':' + webPort;
    }
}
