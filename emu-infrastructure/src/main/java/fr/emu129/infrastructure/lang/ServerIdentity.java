package fr.emu129.infrastructure.lang;

import java.util.Objects;

/**
 * Ce que le client affiche du serveur, normalement lu dans le fichier lang « servers » d'Ankama.
 *
 * @param id          identifiant annoncé dans la liste des serveurs (AH)
 * @param name        nom affiché
 * @param description texte affiché quand on survole le serveur
 * @param type        type affiché
 * @param website     adresse du site du serveur, sans « / » final, visée par les liens des textes du client
 */
public record ServerIdentity(int id, String name, String description, ServerType type, String website) {

    public ServerIdentity {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(website, "website");
        if (name.isBlank()) {
            throw new IllegalArgumentException("Server name is blank");
        }
        if (name.indexOf('\0') >= 0 || description.indexOf('\0') >= 0) {
            throw new IllegalArgumentException("Server name and description cannot contain NUL");
        }
        if (website.isBlank() || website.endsWith("/")) {
            throw new IllegalArgumentException("Server website is blank or ends with a slash: " + website);
        }
    }
}
