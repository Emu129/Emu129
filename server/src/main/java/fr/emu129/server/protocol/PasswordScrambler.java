package fr.emu129.server.protocol;

/**
 * Brouillage du mot de passe à la connexion. Le serveur envoie une clé (paquet HC),
 * le client renvoie {@code #1} suivi de deux caractères par caractère du mot de passe.
 * C'est réversible : on retrouve le mot de passe, puis on le compare à l'empreinte BCrypt.
 */
public final class PasswordScrambler {

    private static final String PREFIX = "#1";

    private PasswordScrambler() {
    }

    public static String scramble(String password, String key) {
        StringBuilder sb = new StringBuilder(PREFIX);
        for (int i = 0; i < password.length(); i++) {
            int p = password.charAt(i);
            int k = key.charAt(i);
            sb.append(Hash64.charAt((p / 16 + k) % 64));
            sb.append(Hash64.charAt((p % 16 + k) % 64));
        }
        return sb.toString();
    }

    /** @throws IllegalArgumentException si le format est invalide */
    public static String unscramble(String scrambled, String key) {
        if (!scrambled.startsWith(PREFIX) || (scrambled.length() - PREFIX.length()) % 2 != 0) {
            throw new IllegalArgumentException("Mot de passe brouillé mal formé");
        }
        String body = scrambled.substring(PREFIX.length());
        if (body.length() / 2 > key.length()) {
            throw new IllegalArgumentException("Mot de passe plus long que la clé");
        }
        StringBuilder sb = new StringBuilder(body.length() / 2);
        for (int i = 0; i < body.length(); i += 2) {
            int k = key.charAt(i / 2);
            int high = Math.floorMod(Hash64.indexOf(body.charAt(i)) - k, 64);
            int low = Math.floorMod(Hash64.indexOf(body.charAt(i + 1)) - k, 64);
            if (high > 15 || low > 15) {
                throw new IllegalArgumentException("Mot de passe brouillé incohérent avec la clé");
            }
            sb.append((char) (high * 16 + low));
        }
        return sb.toString();
    }
}
