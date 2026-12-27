package fr.emu129.domain.monster;

/**
 * Monstre qu'un PNJ lance contre un joueur.
 *
 * @param grade grade du monstre, à partir de 1
 */
public record SummonedMonster(int monsterId, int grade) {

    public SummonedMonster {
        if (monsterId <= 0 || grade <= 0) {
            throw new IllegalArgumentException("Invalid monster: " + monsterId + " grade " + grade);
        }
    }
}
