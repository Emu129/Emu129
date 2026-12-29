package fr.emu129.bootstrap.config;

import java.util.Set;

import fr.emu129.infrastructure.lang.ServerType;

/**
 * Un serveur de jeu tel que l'écran de connexion le montre.
 *
 * @param type    type affiché ; il ne change aucune règle
 * @param image   illustration : numéro d'une illustration du client ou chemin d'un .swf ; vide pour celle du client
 * @param plugins plugins activés sur ce serveur
 */
public record AnnouncedServer(int id, String name, String description, ServerType type, String image,
                              Set<String> plugins) {
}
