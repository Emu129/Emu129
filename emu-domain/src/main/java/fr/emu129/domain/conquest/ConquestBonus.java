package fr.emu129.domain.conquest;

/**
 * Ce que rapportent les zones de son camp, en pour cent de l'expérience, du butin et des récoltes : la balance du monde
 * donne une base, d'autant plus forte que le camp est minoritaire, et le grade la multiplie. Dans les zones de l'ennemi,
 * la même base se perd.
 */
public final class ConquestBonus {

    /** Part du monde en dessous de laquelle commence chaque palier, et sa base. */
    private static final int[][] BASES = {
        {83, 2}, {62, 3}, {50, 4}, {41, 5}, {35, 6}, {31, 7}, {27, 8}, {25, 9}, {22, 10}, {20, 11}, {19, 12},
        {17, 13}, {16, 14}, {15, 15}, {14, 16}, {13, 17}, {12, 19}, {11, 20}, {10, 22}};
    private static final int HIGHEST_BASE = 25;
    /** Grade à partir duquel chaque multiplicateur s'applique. */
    private static final int[][] MULTIPLIERS = {{10, 4}, {7, 3}, {4, 2}};

    private ConquestBonus() {
    }

    /** @param worldShare part de son camp dans la balance du monde, de 0 à 100 */
    public static int baseFor(int worldShare) {
        for (int[] step : BASES) {
            if (worldShare >= step[0]) {
                return step[1];
            }
        }
        return HIGHEST_BASE;
    }

    public static int multiplierOf(int grade) {
        for (int[] step : MULTIPLIERS) {
            if (grade >= step[0]) {
                return step[1];
            }
        }
        return 1;
    }
}
