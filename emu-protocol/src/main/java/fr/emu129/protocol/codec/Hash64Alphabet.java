package fr.emu129.protocol.codec;

/** Alphabet base 64 propre au client 1.29 (différent du Base64 standard). */
public final class Hash64Alphabet {

    public static final String CHARACTERS = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_";
    public static final int SIZE = CHARACTERS.length();

    private Hash64Alphabet() {
    }

    public static char charAt(int index) {
        return CHARACTERS.charAt(index);
    }

    public static int indexOf(char character) {
        int index = CHARACTERS.indexOf(character);
        if (index < 0) {
            throw new IllegalArgumentException("Character outside the hash alphabet: " + character);
        }
        return index;
    }
}
