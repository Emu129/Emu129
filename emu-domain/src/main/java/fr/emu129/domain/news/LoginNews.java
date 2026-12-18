package fr.emu129.domain.news;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Une news de l'écran de connexion du client.
 *
 * @param title       titre affiché dans la liste
 * @param link        page ouverte au clic ; vide pour aucune
 * @param icon        adresse d'une image affichée à côté du titre ; vide pour aucune
 * @param publishedOn date affichée au-dessus du titre
 */
public record LoginNews(String title, String link, String icon, LocalDate publishedOn) {

    public LoginNews {
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(link, "link");
        Objects.requireNonNull(icon, "icon");
        Objects.requireNonNull(publishedOn, "publishedOn");
    }
}
