package fr.emu129.bootstrap.config;

/**
 * Un serveur de jeu tel que l'écran de connexion le montre.
 *
 * @param image illustration : numéro d'une illustration du client ou chemin d'un .swf ; vide pour celle du client
 */
public record AnnouncedServer(int id, String name, String description, String image) {
}
