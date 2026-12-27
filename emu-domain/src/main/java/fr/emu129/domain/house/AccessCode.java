package fr.emu129.domain.house;

import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Code d'une porte ou d'un coffre, tel que le client le compose : jusqu'à huit cases, chacune avec un chiffre ou vide
 * ({@code _}). Sans aucun chiffre, il n'y a pas de code.
 */
public record AccessCode(String symbols) {

    public static final int SLOTS = 8;
    private static final Pattern FORMAT = Pattern.compile("[0-9_]{0," + SLOTS + "}");
    /** Rien à composer. */
    public static final AccessCode NONE = new AccessCode("");

    public AccessCode {
        Objects.requireNonNull(symbols, "symbols");
        if (!FORMAT.matcher(symbols).matches()) {
            throw new IllegalArgumentException("Invalid code");
        }
        if (symbols.chars().allMatch(symbol -> symbol == '_')) {
            symbols = "";
        }
    }

    /** @return vide si le texte ne peut pas venir de la fenêtre du client */
    public static Optional<AccessCode> parse(String text) {
        return FORMAT.matcher(text).matches() ? Optional.of(new AccessCode(text)) : Optional.empty();
    }

    /** Vrai s'il faut le connaître pour entrer ou ouvrir. */
    public boolean locks() {
        return !symbols.isEmpty();
    }

    /** Vrai si donner ce code suffit : toujours, quand rien n'est verrouillé. */
    public boolean opensWith(AccessCode given) {
        return !locks() || equals(given);
    }

    /** Un code n'a rien à faire dans les journaux. */
    @Override
    public String toString() {
        return locks() ? "AccessCode[set]" : "AccessCode[none]";
    }
}
