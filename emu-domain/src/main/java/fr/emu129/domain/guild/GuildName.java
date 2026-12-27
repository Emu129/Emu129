package fr.emu129.domain.guild;

import java.util.Locale;
import java.util.Optional;

/**
 * Nom d'une guilde, avec les règles de la fenêtre de création du client : 3 à 30 lettres sans accent, tirets et
 * espaces ; au plus trois tirets, jamais dans les deux premiers caractères ; une majuscule au début, et ailleurs
 * seulement après un tiret ou une espace ; au moins une voyelle ; pas plus de trois lettres identiques à la suite.
 */
public record GuildName(String value) {

    public static final int MIN_LENGTH = 3;
    public static final int MAX_LENGTH = 30;
    private static final int MAX_DASHES = 3;
    private static final int MAX_REPEATS = 3;
    private static final String VOWELS = "aeiouy";

    public GuildName {
        if (!isValid(value)) {
            throw new IllegalArgumentException("Invalid guild name: " + value);
        }
    }

    public static Optional<GuildName> parse(String raw) {
        return isValid(raw) ? Optional.of(new GuildName(raw)) : Optional.empty();
    }

    /** Deux noms qui ne diffèrent que par leurs majuscules sont le même. */
    public String key() {
        return value.toLowerCase(Locale.ROOT);
    }

    private static boolean isValid(String raw) {
        if (raw == null || raw.length() < MIN_LENGTH || raw.length() > MAX_LENGTH
                || !raw.matches("[A-Z][A-Za-z][A-Za-z \\-]*") && !raw.matches("[A-Z] [A-Za-z \\-]*")) {
            return false;
        }
        return !raw.endsWith(" ") && !raw.endsWith("-")
                && raw.chars().filter(letter -> letter == '-').count() <= MAX_DASHES
                && raw.toLowerCase(Locale.ROOT).chars().anyMatch(letter -> VOWELS.indexOf(letter) >= 0)
                && capitalsStartWords(raw) && !repeatsTooMuch(raw);
    }

    private static boolean capitalsStartWords(String raw) {
        for (int i = 1; i < raw.length(); i++) {
            char before = raw.charAt(i - 1);
            if (Character.isUpperCase(raw.charAt(i)) && before != ' ' && before != '-') {
                return false;
            }
        }
        return true;
    }

    private static boolean repeatsTooMuch(String raw) {
        int repeats = 1;
        String lower = raw.toLowerCase(Locale.ROOT);
        for (int i = 1; i < lower.length(); i++) {
            repeats = lower.charAt(i) == lower.charAt(i - 1) ? repeats + 1 : 1;
            if (repeats > MAX_REPEATS) {
                return true;
            }
        }
        return false;
    }
}
