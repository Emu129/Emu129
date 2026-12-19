package fr.emu129.domain.character;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Nom de personnage, validé et mis en forme comme dans le jeu :
 * lettres sans accent, au plus un tiret (ni au début ni à la fin), pas trois lettres
 * identiques à la suite, 2 à 20 caractères, pas de mot réservé au staff.
 * Exemple : "bOU-tal" devient "Bou-Tal".
 *
 * <p>Un maître du jeu peut aussi donner un nom libre (« [Admin]Bou-Tal ») : 2 à 20 caractères, sans espace ni
 * caractère qui sépare les champs des paquets du client. Un tel nom est gardé tel quel.
 */
public record CharacterName(String value) {

    public static final int MIN_LENGTH = 2;
    public static final int MAX_LENGTH = 20;
    private static final List<String> RESERVED_WORDS = List.of("admin", "modo", "mj", "ankama");
    /** Séparateurs des paquets (GM, tchat, liens du tchat, console) : jamais dans un nom. */
    private static final String FORBIDDEN_IN_STAFF_NAMES = ";|,*<>\"'&~%#:^\\";

    public CharacterName {
        if (isValid(value)) {
            value = normalize(value);
        } else if (!isValidStaffName(value)) {
            throw new IllegalArgumentException("Invalid character name: " + value);
        }
    }

    /** Un nom choisi par un joueur, selon les règles du jeu. */
    public static Optional<CharacterName> parse(String raw) {
        return isValid(raw) ? Optional.of(new CharacterName(raw)) : Optional.empty();
    }

    /** Un nom donné par un maître du jeu : celui d'un joueur, mis en forme, ou sinon un nom libre, gardé tel quel. */
    public static Optional<CharacterName> parseStaffName(String raw) {
        return isValid(raw) || isValidStaffName(raw) ? Optional.of(new CharacterName(raw)) : Optional.empty();
    }

    /** 2 à 20 caractères, dont au moins une lettre, sans espace ni séparateur des paquets du client. */
    public static boolean isValidStaffName(String raw) {
        if (raw == null || raw.length() < MIN_LENGTH || raw.length() > MAX_LENGTH) {
            return false;
        }
        return raw.chars().anyMatch(Character::isLetter)
                && raw.chars().noneMatch(current -> current <= ' ' || Character.isWhitespace(current)
                        || Character.isISOControl(current) || FORBIDDEN_IN_STAFF_NAMES.indexOf(current) >= 0);
    }

    public static boolean isValid(String raw) {
        if (raw == null || raw.length() < MIN_LENGTH || raw.length() > MAX_LENGTH) {
            return false;
        }
        String lower = raw.toLowerCase(Locale.ROOT);
        if (RESERVED_WORDS.stream().anyMatch(lower::contains) || lower.startsWith("-") || lower.endsWith("-")) {
            return false;
        }
        int dashCount = 0;
        for (int i = 0; i < lower.length(); i++) {
            char current = lower.charAt(i);
            if (current == '-') {
                dashCount++;
            } else if (current < 'a' || current > 'z') {
                return false;
            } else if (i >= 2 && lower.charAt(i - 1) == current && lower.charAt(i - 2) == current) {
                return false;
            }
        }
        return dashCount <= 1;
    }

    private static String normalize(String raw) {
        StringBuilder normalized = new StringBuilder(raw.length());
        boolean capitalizeNext = true;
        for (char current : raw.toLowerCase(Locale.ROOT).toCharArray()) {
            normalized.append(capitalizeNext ? Character.toUpperCase(current) : current);
            capitalizeNext = current == '-';
        }
        return normalized.toString();
    }
}
