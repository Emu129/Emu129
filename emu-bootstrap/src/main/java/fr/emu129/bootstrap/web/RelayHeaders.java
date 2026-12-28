package fr.emu129.bootstrap.web;

/** En-têtes qu'ajoute le serveur de connexion quand il relaie une requête du site au serveur de jeu. */
public final class RelayHeaders {

    /** Prouve que la requête vient du serveur de connexion ({@code emu.network.link-secret}). */
    public static final String SECRET = "X-Emu-Link-Secret";
    /** Compte connecté au site, déjà vérifié par le serveur de connexion. */
    public static final String ACCOUNT = "X-Emu-Account";

    private RelayHeaders() {
    }
}
