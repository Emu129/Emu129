package fr.emu129.bootstrap.config;

import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Où un serveur de jeu garde ses personnages dans la base PostgreSQL principale ({@code emu.saves}, par identifiant).
 *
 * @param schema   son schéma, qu'il crée lui-même
 * @param copyFrom schéma d'où viennent ses personnages si le sien n'existe pas encore ; {@code main} : celui de la base
 *                 principale ; vide : il commence sans personne
 */
record SavedSchema(@DefaultValue("") String schema, @DefaultValue("") String copyFrom) {

    private static final String MAIN = "main";

    SaveLocation copiedLocation(SaveLocation main) {
        return copyFrom.equals(MAIN) ? main : main.inSchema(copyFrom);
    }
}
