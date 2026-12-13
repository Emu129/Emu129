package fr.emu129.infrastructure.lang;

import java.util.Objects;

/**
 * Ce que le client affiche du serveur, normalement lu dans le fichier lang « servers » d'Ankama.
 *
 * @param id          identifiant annoncé dans la liste des serveurs (AH)
 * @param name        nom affiché
 * @param description texte affiché quand on survole le serveur
 */
public record ServerIdentity(int id, String name, String description) {

    public ServerIdentity {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(description, "description");
        if (name.isBlank()) {
            throw new IllegalArgumentException("Server name is blank");
        }
        if (name.indexOf('\0') >= 0 || description.indexOf('\0') >= 0) {
            throw new IllegalArgumentException("Server name and description cannot contain NUL");
        }
    }
}
