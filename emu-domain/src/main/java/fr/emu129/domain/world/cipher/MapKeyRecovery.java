package fr.emu129.domain.world.cipher;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.ToDoubleFunction;

import fr.emu129.domain.world.CellAlphabet;
import fr.emu129.domain.world.GameMap;

/**
 * Retrouve la clé d'une carte à partir de son seul fichier client.
 *
 * <p>Le chiffrement est un XOR avec une clé répétée (Vigenère) : chaque caractère de la clé ne touche
 * qu'une colonne de caractères. On cherche d'abord la longueur de la clé, puis chaque caractère, en
 * gardant celui qui donne les cellules les plus vraisemblables selon {@link CellStatistics}.
 * Le résultat n'est rendu que s'il déchiffre la carte en cellules valides.
 */
public final class MapKeyRecovery {

    static final int MIN_KEY_LENGTH = 100;
    static final int MAX_KEY_LENGTH = 300;
    /** Une clé deux fois plus courte qui explique presque aussi bien les données est préférée. */
    private static final double LENGTH_TOLERANCE = 0.03;
    private static final double FOLD_AGREEMENT = 0.6;
    private static final int[] FOLD_FACTORS = {2, 3};
    private static final int PAIR_PASSES = 10;
    private static final int CELL_PASSES = 3;
    private static final int CELL = GameMap.ENCODED_CELL_LENGTH;
    private static final int CANDIDATES = MapCipher.LAST_KEY_CHARACTER - MapCipher.FIRST_KEY_CHARACTER + 1;

    private final CellStatistics statistics;

    public MapKeyRecovery(CellStatistics statistics) {
        this.statistics = Objects.requireNonNull(statistics, "statistics");
    }

    /** La clé (non hexadécimale) qui ouvre ces données chiffrées, si on la trouve. */
    public Optional<String> recover(byte[] encrypted) {
        Objects.requireNonNull(encrypted, "encrypted");
        if (statistics.isEmpty() || encrypted.length < 2 * MIN_KEY_LENGTH) {
            return Optional.empty();
        }
        int[] data = new int[encrypted.length];
        for (int i = 0; i < data.length; i++) {
            data[i] = encrypted[i] & 0xFF;
        }
        int[] aligned = fold(guessKey(data));
        refineWithPairs(data, aligned);
        refineWithCells(data, aligned, statistics::cell);
        Map<String, Integer> local = cellsOf(data, aligned);
        int cellCount = data.length / CELL;
        refineWithCells(data, aligned, cell -> Math.log(
                0.5 * local.getOrDefault(cell, 0) / cellCount + 0.5 * Math.exp(statistics.cell(cell)) + Double.MIN_VALUE));
        String key = unalign(aligned);
        return CellAlphabet.isCellData(MapCipher.decrypt(encrypted, key)) ? Optional.of(key) : Optional.empty();
    }

    /**
     * Première estimation : pour chaque longueur possible, le meilleur caractère de chaque colonne
     * selon la seule place dans la cellule. Renvoie la clé alignée sur les données (rotation comprise).
     */
    private int[] guessKey(int[] data) {
        int n = data.length;
        double[][] scores = new double[CANDIDATES][n];
        for (int candidate = 0; candidate < CANDIDATES; candidate++) {
            int keyCharacter = MapCipher.FIRST_KEY_CHARACTER + candidate;
            for (int i = 0; i < n; i++) {
                scores[candidate][i] = statistics.single(i % CELL, data[i] ^ keyCharacter);
            }
        }
        int maxLength = Math.min(MAX_KEY_LENGTH, n / 2);
        double[] quality = new double[maxLength];
        int[][] keys = new int[maxLength][];
        double best = Double.NEGATIVE_INFINITY;
        for (int length = MIN_KEY_LENGTH; length < maxLength; length++) {
            int[] key = new int[length];
            double total = 0;
            for (int column = 0; column < length; column++) {
                double columnBest = Double.NEGATIVE_INFINITY;
                for (int candidate = 0; candidate < CANDIDATES; candidate++) {
                    double sum = 0;
                    for (int i = column; i < n; i += length) {
                        sum += scores[candidate][i];
                    }
                    if (sum > columnBest) {
                        columnBest = sum;
                        key[column] = MapCipher.FIRST_KEY_CHARACTER + candidate;
                    }
                }
                total += columnBest;
            }
            quality[length] = total / n;
            keys[length] = key;
            best = Math.max(best, quality[length]);
        }
        for (int length = MIN_KEY_LENGTH; length < maxLength; length++) {
            if (quality[length] >= best - LENGTH_TOLERANCE) {
                return keys[length];
            }
        }
        throw new IllegalStateException("No key length evaluated");
    }

    /** Une clé qui se répète (L = 2×l ou 3×l) est ramenée à sa vraie longueur. */
    private static int[] fold(int[] key) {
        for (int factor : FOLD_FACTORS) {
            int length = key.length / factor;
            if (key.length % factor != 0 || length < MIN_KEY_LENGTH) {
                continue;
            }
            int agreeing = 0;
            for (int i = 0; i < key.length; i++) {
                if (key[i] == key[i % length]) {
                    agreeing++;
                }
            }
            if (agreeing >= FOLD_AGREEMENT * key.length) {
                return Arrays.copyOf(key, length);
            }
        }
        return key;
    }

    /** Chaque caractère est revu en tenant compte de ses voisins déchiffrés. */
    private void refineWithPairs(int[] data, int[] key) {
        int n = data.length;
        int length = key.length;
        for (int pass = 0; pass < PAIR_PASSES; pass++) {
            boolean changed = false;
            for (int column = 0; column < length; column++) {
                int bestCharacter = key[column];
                double best = Double.NEGATIVE_INFINITY;
                for (int candidate = MapCipher.FIRST_KEY_CHARACTER; candidate <= MapCipher.LAST_KEY_CHARACTER;
                     candidate++) {
                    double score = 0;
                    for (int i = column; i < n; i += length) {
                        int plain = data[i] ^ candidate;
                        score += i == 0
                                ? statistics.single(0, plain)
                                : statistics.pair(i % CELL, data[i - 1] ^ key[(i - 1) % length], plain);
                        if (i + 1 < n) {
                            score += statistics.pair((i + 1) % CELL, plain, data[i + 1] ^ key[(i + 1) % length]);
                        }
                    }
                    if (score > best) {
                        best = score;
                        bestCharacter = candidate;
                    }
                }
                if (bestCharacter != key[column]) {
                    key[column] = bestCharacter;
                    changed = true;
                }
            }
            if (!changed) {
                return;
            }
        }
    }

    /** Dernière passe sur les cellules entières : départage les caractères encore ambigus. */
    private static void refineWithCells(int[] data, int[] key, ToDoubleFunction<String> cellScore) {
        int n = data.length;
        int length = key.length;
        char[] plain = new char[n];
        for (int i = 0; i < n; i++) {
            plain[i] = (char) (data[i] ^ key[i % length]);
        }
        for (int pass = 0; pass < CELL_PASSES; pass++) {
            boolean changed = false;
            for (int column = 0; column < length; column++) {
                int bestCharacter = key[column];
                double best = Double.NEGATIVE_INFINITY;
                for (int candidate = MapCipher.FIRST_KEY_CHARACTER; candidate <= MapCipher.LAST_KEY_CHARACTER;
                     candidate++) {
                    if (!decryptsColumn(data, column, length, candidate)) {
                        continue;
                    }
                    for (int i = column; i < n; i += length) {
                        plain[i] = (char) (data[i] ^ candidate);
                    }
                    double score = 0;
                    int lastCell = -1;
                    for (int i = column; i < n; i += length) {
                        int cell = i / CELL;
                        if (cell != lastCell && (cell + 1) * CELL <= n) {
                            score += cellScore.applyAsDouble(new String(plain, cell * CELL, CELL));
                        }
                        lastCell = cell;
                    }
                    if (score > best) {
                        best = score;
                        bestCharacter = candidate;
                    }
                }
                for (int i = column; i < n; i += length) {
                    plain[i] = (char) (data[i] ^ bestCharacter);
                }
                if (bestCharacter != key[column]) {
                    key[column] = bestCharacter;
                    changed = true;
                }
            }
            if (!changed) {
                return;
            }
        }
    }

    private static boolean decryptsColumn(int[] data, int column, int length, int candidate) {
        for (int i = column; i < data.length; i += length) {
            if (!CellAlphabet.contains((char) (data[i] ^ candidate))) {
                return false;
            }
        }
        return true;
    }

    private static Map<String, Integer> cellsOf(int[] data, int[] key) {
        Map<String, Integer> cells = new HashMap<>();
        char[] cell = new char[CELL];
        for (int start = 0; start + CELL <= data.length; start += CELL) {
            for (int i = 0; i < CELL; i++) {
                cell[i] = (char) (data[start + i] ^ key[(start + i) % key.length]);
            }
            cells.merge(new String(cell), 1, Integer::sum);
        }
        return cells;
    }

    /**
     * Les données commencent au caractère {@code shift} de la clé ; ce décalage ne dépend que de la
     * somme des caractères, qui ne change pas avec la rotation.
     */
    private static String unalign(int[] aligned) {
        StringBuilder rotated = new StringBuilder(aligned.length);
        for (int character : aligned) {
            rotated.append((char) character);
        }
        int shift = MapCipher.shift(rotated.toString()) % aligned.length;
        StringBuilder key = new StringBuilder(aligned.length);
        for (int i = 0; i < aligned.length; i++) {
            key.append(rotated.charAt(Math.floorMod(i - shift, aligned.length)));
        }
        return key.toString();
    }
}
