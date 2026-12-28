package fr.emu129.infrastructure.lang;

/** Le type de serveur que le client affiche (texte SERVER_GAME_TYPE_n). Il ne change aucune règle de jeu. */
public enum ServerType {
    CLASSIC(0),
    TEMPORIS(6);

    private final int clientId;

    ServerType(int clientId) {
        this.clientId = clientId;
    }

    int clientId() {
        return clientId;
    }
}
