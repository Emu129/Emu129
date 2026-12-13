package fr.emu129.application.port.out;

/**
 * Le lien vers le client d'un joueur en jeu. L'adaptateur réseau l'implémente et traduit
 * chaque notification en messages du protocole. Peut être appelé depuis n'importe quel thread.
 */
public interface PlayerConnection {

    void notify(GameNotification notification);
}
