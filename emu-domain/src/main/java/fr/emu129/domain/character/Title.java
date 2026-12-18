package fr.emu129.domain.character;

import java.util.Objects;

/**
 * Titre porté ou possédé par un personnage : une entrée du fichier lang « titles » du client (PT[id]), et le texte
 * qui remplace son « %1 », par exemple le nom d'un autre personnage pour « Goule de %1 ».
 *
 * @param parameter vide si le titre n'en a pas besoin
 */
public record Title(int id, String parameter) {

    public static final int MAX_PARAMETER_LENGTH = 30;

    public Title {
        if (id <= 0) {
            throw new IllegalArgumentException("Invalid title id: " + id);
        }
        Objects.requireNonNull(parameter, "parameter");
        // Le paramètre voyage dans GM, où « ; », « | », « , » et « * » séparent les champs.
        if (parameter.length() > MAX_PARAMETER_LENGTH || parameter.chars().anyMatch(Title::isSeparator)) {
            throw new IllegalArgumentException("Invalid title parameter: " + parameter);
        }
    }

    public Title(int id) {
        this(id, "");
    }

    /** Un paramètre que GM peut transporter tel quel. */
    public static boolean isValidParameter(String parameter) {
        return parameter != null && parameter.length() <= MAX_PARAMETER_LENGTH
                && parameter.chars().noneMatch(Title::isSeparator);
    }

    private static boolean isSeparator(int character) {
        return character == ';' || character == '|' || character == ',' || character == '*' || character < ' ';
    }
}
