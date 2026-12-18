package fr.emu129.domain.news;

import java.util.Objects;

/**
 * Un encart du bas de l'écran de connexion du client (là où Ankama mettait ses cadeaux et offres).
 *
 * @param image       fichier de clips/gifts du client (par exemple dragodinde.swf), ou adresse http d'une image
 * @param description texte affiché au survol
 * @param link        page ouverte au clic ; vide pour aucune
 */
public record LoginBanner(String image, String description, String link) {

    public LoginBanner {
        Objects.requireNonNull(image, "image");
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(link, "link");
    }
}
