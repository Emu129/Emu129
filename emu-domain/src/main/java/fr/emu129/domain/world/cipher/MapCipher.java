package fr.emu129.domain.world.cipher;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.Objects;

/**
 * Chiffrement des cartes du client 1.29 : les cellules d'un fichier data/maps/&lt;id&gt;_&lt;version&gt;X.swf
 * sont un XOR avec une clé répétée, décalée d'un « checksum » de la clé.
 *
 * <p>La clé circule en hexadécimal (paquet GDM) ; une fois décodée, c'est un texte échappé façon URL.
 */
public final class MapCipher {

    /** Premier et dernier caractère possibles d'une clé. */
    public static final int FIRST_KEY_CHARACTER = 32;
    public static final int LAST_KEY_CHARACTER = 127;

    private static final int CHECKSUM_MODULO = 16;
    private static final int HEX_RADIX = 16;
    private static final HexFormat HEX = HexFormat.of();

    private MapCipher() {
    }

    /** Clé hexadécimale (base, paquet GDM) vers la clé utilisée pour le XOR. */
    public static String decodeKey(String hexKey) {
        Objects.requireNonNull(hexKey, "hexKey");
        return unescape(new String(HEX.parseHex(hexKey), StandardCharsets.ISO_8859_1));
    }

    /** Opération inverse de {@link #decodeKey} : seul « % » a besoin d'être échappé. */
    public static String encodeKey(String key) {
        Objects.requireNonNull(key, "key");
        return HEX.formatHex(key.replace("%", "%25").getBytes(StandardCharsets.ISO_8859_1));
    }

    /** Décalage de départ dans la clé, toujours pair. */
    public static int shift(String key) {
        int sum = 0;
        for (int i = 0; i < key.length(); i++) {
            sum += key.charAt(i) % CHECKSUM_MODULO;
        }
        return sum % CHECKSUM_MODULO * 2;
    }

    public static String decrypt(byte[] encrypted, String key) {
        Objects.requireNonNull(encrypted, "encrypted");
        if (key.isEmpty()) {
            throw new IllegalArgumentException("Empty key");
        }
        int shift = shift(key);
        StringBuilder plain = new StringBuilder(encrypted.length);
        for (int i = 0; i < encrypted.length; i++) {
            plain.append((char) ((encrypted[i] & 0xFF) ^ key.charAt((i + shift) % key.length())));
        }
        return unescape(plain.toString());
    }

    /** Équivalent du unescape de Flash : « %XX » devient l'octet XX, le reste ne bouge pas. */
    static String unescape(String text) {
        if (text.indexOf('%') < 0) {
            return text;
        }
        ByteArrayOutputStream bytes = new ByteArrayOutputStream(text.length());
        for (int i = 0; i < text.length(); i++) {
            char current = text.charAt(i);
            if (current == '%' && i + 2 < text.length() && isHex(text, i + 1)) {
                bytes.write(Integer.parseInt(text, i + 1, i + 3, HEX_RADIX));
                i += 2;
            } else {
                bytes.write(current);
            }
        }
        return bytes.toString(StandardCharsets.ISO_8859_1);
    }

    private static boolean isHex(String text, int index) {
        return Character.digit(text.charAt(index), HEX_RADIX) >= 0
                && Character.digit(text.charAt(index + 1), HEX_RADIX) >= 0;
    }
}
