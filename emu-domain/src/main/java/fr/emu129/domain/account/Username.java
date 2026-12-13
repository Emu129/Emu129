package fr.emu129.domain.account;

import java.util.Locale;
import java.util.regex.Pattern;

/** Nom de connexion, insensible à la casse : il est stocké en minuscules. */
public record Username(String value) {

    private static final Pattern FORMAT = Pattern.compile("^[a-z0-9_-]{1,32}$");

    public Username {
        if (value == null) {
            throw new IllegalArgumentException("Username is required");
        }
        value = value.trim().toLowerCase(Locale.ROOT);
        if (!FORMAT.matcher(value).matches()) {
            throw new IllegalArgumentException("Invalid username: " + value);
        }
    }
}
