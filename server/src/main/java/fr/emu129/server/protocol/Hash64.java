package fr.emu129.server.protocol;

/** Alphabet base 64 propre au client 1.29 (différent du Base64 standard). */
public final class Hash64 {

    public static final String ALPHABET = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_";

    private Hash64() {
    }

    public static char charAt(int index) {
        return ALPHABET.charAt(index);
    }

    public static int indexOf(char c) {
        int i = ALPHABET.indexOf(c);
        if (i < 0) {
            throw new IllegalArgumentException("Caractère hors alphabet : " + c);
        }
        return i;
    }
}
