package fr.emu129.domain.world.cipher;

import java.util.SplittableRandom;

/** Cartes inventées mais réalistes : quelques cellules types, avec un peu de variété. */
final class SyntheticMaps {

    static final int CELLS = 479;
    private static final String[] COMMON = {
        "Hhaaeaaaaa", "HhGaeaaaaa", "GhaaeaaaaW", "Hhbaeaaaaa", "HhWaeaaaaa", "GhaaeaaaaX", "HhaCeaaaaa",
        "Hhameaaaaa", "Gha7eaaaaa", "Hhajeaaaaa"};
    private static final String ALPHABET = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_";

    private final SplittableRandom random;

    SyntheticMaps(long seed) {
        this.random = new SplittableRandom(seed);
    }

    String cellData() {
        StringBuilder data = new StringBuilder(CELLS * 10);
        for (int cell = 0; cell < CELLS; cell++) {
            int pick = Math.min(COMMON.length - 1, (int) (-Math.log(random.nextDouble()) * 2));
            char[] chars = COMMON[pick].toCharArray();
            if (random.nextInt(4) == 0) {
                chars[2 + random.nextInt(8)] = ALPHABET.charAt(random.nextInt(ALPHABET.length()));
            }
            data.append(chars);
        }
        return data.toString();
    }

    String key(int length) {
        StringBuilder key = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            key.append((char) random.nextInt(MapCipher.FIRST_KEY_CHARACTER, MapCipher.LAST_KEY_CHARACTER + 1));
        }
        return key.toString();
    }

    static byte[] encrypt(String plain, String key) {
        int shift = MapCipher.shift(key);
        byte[] encrypted = new byte[plain.length()];
        for (int i = 0; i < encrypted.length; i++) {
            encrypted[i] = (byte) (plain.charAt(i) ^ key.charAt((i + shift) % key.length()));
        }
        return encrypted;
    }
}
