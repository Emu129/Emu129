package fr.emu129.domain.world;

import java.util.Arrays;

/** Alphabet du client pour encoder les cellules : chaque caractère porte 6 bits. */
public final class CellAlphabet {

    public static final String CHARACTERS = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_";

    private static final int ASCII = 128;
    private static final int[] VALUES = new int[ASCII];

    static {
        Arrays.fill(VALUES, -1);
        for (int i = 0; i < CHARACTERS.length(); i++) {
            VALUES[CHARACTERS.charAt(i)] = i;
        }
    }

    private CellAlphabet() {
    }

    /** Valeur 0..63 du caractère, -1 s'il n'appartient pas à l'alphabet. */
    public static int valueOf(char character) {
        return character < ASCII ? VALUES[character] : -1;
    }

    public static boolean contains(char character) {
        return valueOf(character) >= 0;
    }

    /** Vrai si le texte n'est fait que de cellules complètes écrites dans l'alphabet. */
    public static boolean isCellData(String data) {
        if (data.isEmpty() || data.length() % GameMap.ENCODED_CELL_LENGTH != 0) {
            return false;
        }
        for (int i = 0; i < data.length(); i++) {
            if (!contains(data.charAt(i))) {
                return false;
            }
        }
        return true;
    }
}
