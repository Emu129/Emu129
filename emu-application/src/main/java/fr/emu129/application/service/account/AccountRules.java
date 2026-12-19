package fr.emu129.application.service.account;

import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

/** Règles communes aux comptes créés ou modifiés depuis le site. */
final class AccountRules {

    static final int MIN_PASSWORD_LENGTH = 4;
    // BCrypt ignore tout ce qui dépasse 72 octets
    static final int MAX_PASSWORD_BYTES = 72;
    static final int MAX_SECRET_LENGTH = 100;

    private static final Pattern NICKNAME = Pattern.compile("^[A-Za-z][A-Za-z0-9_-]{2,19}$");

    private AccountRules() {
    }

    static boolean isValidPassword(String password) {
        return password != null
                && password.length() >= MIN_PASSWORD_LENGTH
                && password.getBytes(StandardCharsets.UTF_8).length <= MAX_PASSWORD_BYTES
                && password.chars().noneMatch(Character::isISOControl);
    }

    static boolean isValidNickname(String nickname) {
        return nickname != null && NICKNAME.matcher(nickname).matches();
    }

    static String truncateSecret(String value) {
        String trimmed = value == null ? "" : value.trim();
        return trimmed.length() <= MAX_SECRET_LENGTH ? trimmed : trimmed.substring(0, MAX_SECRET_LENGTH);
    }
}
