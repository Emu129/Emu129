package fr.emu129.protocol.codec;

import java.util.random.RandomGenerator;

/** Clé envoyée par le serveur de connexion (paquet HC) et utilisée pour brouiller le mot de passe. */
public record ConnectionKey(String value) {

    public static final int LENGTH = 32;
    private static final String LETTERS = "abcdefghijklmnopqrstuvwxyz";

    public ConnectionKey {
        if (value == null || value.length() != LENGTH) {
            throw new IllegalArgumentException("A connection key has " + LENGTH + " characters");
        }
    }

    public static ConnectionKey generate(RandomGenerator random) {
        StringBuilder key = new StringBuilder(LENGTH);
        for (int i = 0; i < LENGTH; i++) {
            key.append(LETTERS.charAt(random.nextInt(LETTERS.length())));
        }
        return new ConnectionKey(key.toString());
    }
}
