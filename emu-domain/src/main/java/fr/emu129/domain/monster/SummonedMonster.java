package fr.emu129.domain.monster;

import java.util.List;
import java.util.stream.IntStream;

/**
 * Monstre qu'un PNJ lance contre un joueur.
 *
 * @param grade grade du monstre, à partir de 1, ou {@link #MATCHING_GRADE}
 */
public record SummonedMonster(int monsterId, int grade) {

    /** Le grade dépend du niveau du joueur : le premier dont le niveau dépasse le sien, ou le plus fort. */
    public static final int MATCHING_GRADE = 0;

    public SummonedMonster {
        if (monsterId <= 0 || grade < MATCHING_GRADE) {
            throw new IllegalArgumentException("Invalid monster: " + monsterId + " grade " + grade);
        }
    }

    /** Monstre à la mesure du joueur. */
    public static SummonedMonster matching(int monsterId) {
        return new SummonedMonster(monsterId, MATCHING_GRADE);
    }

    /** Le grade contre un joueur de ce niveau, d'après le niveau de chaque grade, du plus faible au plus fort. */
    public int gradeFor(int playerLevel, List<Integer> levels) {
        if (grade != MATCHING_GRADE) {
            return grade;
        }
        return IntStream.range(0, levels.size()).filter(index -> levels.get(index) > playerLevel).findFirst()
                .orElse(levels.size() - 1) + 1;
    }
}
