package fr.emu129.infrastructure.link;

/** Ce que partagent les deux bouts du lien entre le serveur de connexion et un serveur de jeu. */
final class GameLinkProtocol {

    /** Interface locale : le lien ne sort pas de la machine ou du conteneur. */
    static final String HOST = "127.0.0.1";
    static final String SECRET_HEADER = "X-Emu-Link-Secret";
    static final String STATUS = "/status";
    static final String ADMISSION = "admission";
    static final String CHARACTERS = "characters";
    static final String CONNECTION = "connection";

    private static final String ACCOUNTS = "/accounts/";

    private GameLinkProtocol() {
    }

    static String accountPath(long accountId, String resource) {
        return ACCOUNTS + accountId + '/' + resource;
    }

    static String requireSecret(String secret) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalArgumentException("The link between the login and game servers needs a secret");
        }
        return secret;
    }
}
