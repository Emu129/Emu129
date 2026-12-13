package fr.emu129.domain.world.cipher;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import fr.emu129.domain.world.CellAlphabet;
import fr.emu129.domain.world.GameMap;

/**
 * Ce à quoi ressemblent des cellules de carte en clair, appris sur les cartes déjà connues :
 * fréquence de chaque caractère selon sa place dans la cellule, enchaînements de deux caractères
 * et cellules entières les plus courantes. Sert à reconnaître la bonne clé d'une carte.
 */
public final class CellStatistics {

    static final int CHARACTERS = 256;
    /** Score d'un caractère hors de l'alphabet : rédhibitoire sans être infini. */
    static final double IMPOSSIBLE = -20;
    private static final int CELL = GameMap.ENCODED_CELL_LENGTH;
    private static final double UNSEEN_CELL = Math.log(1e-3);
    private static final double BIGRAM_SMOOTHING = 0.01;

    private final double[][] single;
    private final double[][][] pairs;
    private final Map<String, Integer> cells;
    private final long cellTotal;

    private CellStatistics(double[][] single, double[][][] pairs, Map<String, Integer> cells, long cellTotal) {
        this.single = single;
        this.pairs = pairs;
        this.cells = cells;
        this.cellTotal = cellTotal;
    }

    public static Builder builder() {
        return new Builder();
    }

    /** Log-probabilité du caractère {@code character} à la place {@code position} (0..9) d'une cellule. */
    double single(int position, int character) {
        return single[position][character];
    }

    /** Log-probabilité de {@code character} à {@code position} sachant le caractère qui le précède. */
    double pair(int position, int previous, int character) {
        return pairs[position][previous][character];
    }

    /** Log-probabilité d'une cellule entière : sa fréquence si elle est connue, sinon ses enchaînements. */
    double cell(String cell) {
        Integer count = cells.get(cell);
        if (count != null) {
            return Math.log((double) count / cellTotal);
        }
        double score = UNSEEN_CELL + single[0][cell.charAt(0) & 0xFF];
        for (int i = 1; i < cell.length(); i++) {
            score += pairs[i][cell.charAt(i - 1) & 0xFF][cell.charAt(i) & 0xFF];
        }
        return score;
    }

    public boolean isEmpty() {
        return cellTotal == 0;
    }

    public static final class Builder {

        private final long[][] singleCounts = new long[CELL][CHARACTERS];
        private final double[][][] pairCounts = new double[CELL][CHARACTERS][CHARACTERS];
        private final Map<String, Integer> cells = new HashMap<>();
        private long cellTotal;

        private Builder() {
        }

        /** Ajoute les cellules d'une carte ; les données incomplètes ou invalides sont ignorées. */
        public Builder add(String cellData) {
            if (!CellAlphabet.isCellData(cellData)) {
                return this;
            }
            for (int i = 0; i < cellData.length(); i++) {
                int position = i % CELL;
                singleCounts[position][cellData.charAt(i)]++;
                if (i > 0) {
                    pairCounts[position][cellData.charAt(i - 1)][cellData.charAt(i)]++;
                }
                if (position == 0) {
                    cells.merge(cellData.substring(i, i + CELL), 1, Integer::sum);
                    cellTotal++;
                }
            }
            return this;
        }

        public CellStatistics build() {
            double[][] single = new double[CELL][CHARACTERS];
            double[][][] pairs = new double[CELL][CHARACTERS][CHARACTERS];
            for (int position = 0; position < CELL; position++) {
                Arrays.fill(single[position], IMPOSSIBLE);
                long total = CellAlphabet.CHARACTERS.length();
                for (char character : CellAlphabet.CHARACTERS.toCharArray()) {
                    total += singleCounts[position][character];
                }
                for (char character : CellAlphabet.CHARACTERS.toCharArray()) {
                    single[position][character] = Math.log((singleCounts[position][character] + 1.0) / total);
                }
                for (int previous = 0; previous < CHARACTERS; previous++) {
                    double[] row = pairs[position][previous];
                    Arrays.fill(row, IMPOSSIBLE);
                    double rowTotal = 0;
                    for (char character : CellAlphabet.CHARACTERS.toCharArray()) {
                        rowTotal += pairCounts[position][previous][character] + BIGRAM_SMOOTHING;
                    }
                    for (char character : CellAlphabet.CHARACTERS.toCharArray()) {
                        row[character] = Math.log((pairCounts[position][previous][character] + BIGRAM_SMOOTHING)
                                / rowTotal);
                    }
                }
            }
            return new CellStatistics(single, pairs, Map.copyOf(cells), cellTotal);
        }
    }
}
