package fr.emu129.protocol.codec;

/**
 * Brouillage du mot de passe par le client : {@code #1} puis deux caractères par caractère
 * du mot de passe, calculés avec la clé de connexion. Réversible, donc le serveur peut
 * retrouver le mot de passe et le comparer à une empreinte.
 */
public final class PasswordCipher {

    private static final String PREFIX = "#1";
    private static final int NIBBLE = 16;

    private PasswordCipher() {
    }

    public static String encrypt(String password, ConnectionKey key) {
        if (password.length() > ConnectionKey.LENGTH) {
            throw new IllegalArgumentException("Password longer than the key");
        }
        StringBuilder encrypted = new StringBuilder(PREFIX);
        for (int i = 0; i < password.length(); i++) {
            int passwordChar = password.charAt(i);
            int keyChar = key.value().charAt(i);
            encrypted.append(Hash64Alphabet.charAt((passwordChar / NIBBLE + keyChar) % Hash64Alphabet.SIZE));
            encrypted.append(Hash64Alphabet.charAt((passwordChar % NIBBLE + keyChar) % Hash64Alphabet.SIZE));
        }
        return encrypted.toString();
    }

    /** @throws IllegalArgumentException si le texte n'a pas été produit avec cette clé */
    public static String decrypt(String encrypted, ConnectionKey key) {
        if (!encrypted.startsWith(PREFIX) || (encrypted.length() - PREFIX.length()) % 2 != 0) {
            throw new IllegalArgumentException("Malformed encrypted password");
        }
        String body = encrypted.substring(PREFIX.length());
        if (body.length() / 2 > ConnectionKey.LENGTH) {
            throw new IllegalArgumentException("Encrypted password longer than the key");
        }
        StringBuilder password = new StringBuilder(body.length() / 2);
        for (int i = 0; i < body.length(); i += 2) {
            int keyChar = key.value().charAt(i / 2);
            int high = Math.floorMod(Hash64Alphabet.indexOf(body.charAt(i)) - keyChar, Hash64Alphabet.SIZE);
            int low = Math.floorMod(Hash64Alphabet.indexOf(body.charAt(i + 1)) - keyChar, Hash64Alphabet.SIZE);
            if (high >= NIBBLE || low >= NIBBLE) {
                throw new IllegalArgumentException("Encrypted password does not match the key");
            }
            password.append((char) (high * NIBBLE + low));
        }
        return password.toString();
    }
}
