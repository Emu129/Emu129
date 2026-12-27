package fr.emu129.domain.social;

import java.util.Objects;

/**
 * Note personnelle sur un ami ou un ennemi ; vide s'il n'y en a pas. Le client n'accepte que des lettres, des chiffres et
 * « !?_ » : le reste pourrait couper le message qui la transporte.
 */
public record ContactNote(String text) {

    public static final int MAX_LENGTH = 50;
    public static final ContactNote NONE = new ContactNote("");

    public ContactNote {
        Objects.requireNonNull(text, "text");
        if (text.length() > MAX_LENGTH || !text.equals(clean(text))) {
            throw new IllegalArgumentException("not a contact note");
        }
    }

    /** La note que le joueur a écrite, sans les caractères interdits et coupée à la bonne longueur. */
    public static ContactNote written(String text) {
        String cleaned = clean(text);
        return new ContactNote(cleaned.substring(0, Math.min(cleaned.length(), MAX_LENGTH)));
    }

    private static String clean(String text) {
        return text.replaceAll("[^\\p{L}\\p{N}!?_ ]", "");
    }
}
