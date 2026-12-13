package fr.emu129.core.character;

import java.util.List;
import java.util.Locale;

/**
 * Règles de nom des personnages, proches de celles du jeu : lettres sans accent,
 * au plus un tiret (jamais au début ni à la fin), pas trois lettres identiques
 * à la suite, 2 à 20 caractères, et quelques mots réservés au staff.
 */
public final class CharacterNameValidator {

    private static final List<String> RESERVED = List.of("admin", "modo", "mj", "ankama");

    private CharacterNameValidator() {
    }

    public static boolean isValid(String name) {
        if (name == null || name.length() < 2 || name.length() > 20) {
            return false;
        }
        String lower = name.toLowerCase(Locale.ROOT);
        if (RESERVED.stream().anyMatch(lower::contains)) {
            return false;
        }
        if (lower.startsWith("-") || lower.endsWith("-")) {
            return false;
        }
        int dashes = 0;
        for (int i = 0; i < lower.length(); i++) {
            char c = lower.charAt(i);
            if (c == '-') {
                if (++dashes > 1) {
                    return false;
                }
            } else if (c < 'a' || c > 'z') {
                return false;
            } else if (i >= 2 && lower.charAt(i - 1) == c && lower.charAt(i - 2) == c) {
                return false;
            }
        }
        return true;
    }

    /** Met le nom en forme comme le jeu : majuscule initiale, majuscule après le tiret, le reste en minuscules. */
    public static String normalize(String name) {
        StringBuilder sb = new StringBuilder(name.length());
        boolean upperNext = true;
        for (char c : name.toLowerCase(Locale.ROOT).toCharArray()) {
            sb.append(upperNext ? Character.toUpperCase(c) : c);
            upperNext = c == '-';
        }
        return sb.toString();
    }
}
