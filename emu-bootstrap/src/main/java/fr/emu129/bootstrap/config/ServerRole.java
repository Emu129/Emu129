package fr.emu129.bootstrap.config;

/** Ce que tient un processus. L'image Docker en lance un par serveur, à partir du même jar. */
public enum ServerRole {
    /** Tout dans un seul processus, comme avec Lancer.bat. */
    ALL(true, true, true),
    /** Les comptes, la connexion et le site. */
    LOGIN(false, true, false),
    /** Un serveur de jeu. */
    GAME(false, false, true),
    /** Met les bases à jour puis s'arrête, avant le départ des autres. */
    MIGRATION(true, false, false);

    /** Réglage qui choisit le rôle. */
    public static final String PROPERTY = "emu.role";

    private final boolean migrates;
    private final boolean login;
    private final boolean game;

    ServerRole(boolean migrates, boolean login, boolean game) {
        this.migrates = migrates;
        this.login = login;
        this.game = game;
    }

    /** Un seul processus à la fois touche au schéma des bases. */
    public boolean migrates() {
        return migrates;
    }

    public boolean hasLogin() {
        return login;
    }

    public boolean hasGame() {
        return game;
    }
}
