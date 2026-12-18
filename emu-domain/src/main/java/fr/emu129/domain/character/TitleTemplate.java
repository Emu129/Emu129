package fr.emu129.domain.character;

import java.util.Objects;

/**
 * Un titre tel que le client le connaît (fichier lang « titles », PT[id] = {t, c, pt}).
 *
 * @param text          texte affiché, où « %1 » est remplacé par le paramètre du titre
 * @param color         couleur RGB du texte
 * @param parameterType 0 : le paramètre est un texte ; 1 : c'est le numéro d'un monstre, dont le client affiche
 *                      le nom
 */
public record TitleTemplate(int id, String text, int color, int parameterType) {

    public static final int MONSTER_PARAMETER = 1;
    private static final String PLACEHOLDER = "%1";

    public TitleTemplate {
        Objects.requireNonNull(text, "text");
    }

    /** Le titre attend un paramètre (« %1 » dans son texte). */
    public boolean needsParameter() {
        return text.contains(PLACEHOLDER);
    }

    /** Le texte avec ce paramètre, tel que le client l'affiche pour un paramètre texte. */
    public String describe(String parameter) {
        if (!needsParameter()) {
            return text;
        }
        if (parameterType == MONSTER_PARAMETER) {
            return text.replace(PLACEHOLDER, "monstre " + parameter);
        }
        return text.replace(PLACEHOLDER, parameter.isEmpty() ? "…" : parameter);
    }
}
