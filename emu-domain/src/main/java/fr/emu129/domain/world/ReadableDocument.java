package fr.emu129.domain.world;

import java.util.Objects;
import java.util.OptionalInt;

/**
 * Un livre, un avis de recherche ou un panneau que le client sait afficher : son contenu est dans les fichiers du client.
 *
 * @param version date du fichier du client, qui en complète le nom
 * @param questId quête que propose le lien au bas d'un avis de recherche
 */
public record ReadableDocument(int id, String version, OptionalInt questId) {

    public ReadableDocument {
        if (id <= 0) {
            throw new IllegalArgumentException("Invalid document " + id);
        }
        Objects.requireNonNull(version, "version");
        Objects.requireNonNull(questId, "questId");
    }
}
