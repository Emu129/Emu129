package fr.emu129.domain.job;

/**
 * Une rune de forgemagie : elle ajoute amount à l'effet effectId d'un objet.
 *
 * @param weight poids de la rune, sa puissance : ce que l'objet risque de perdre si elle ne prend qu'à moitié
 */
public record ForgeRune(int templateId, int effectId, int amount, int weight) {

    public ForgeRune {
        if (amount <= 0 || weight <= 0) {
            throw new IllegalArgumentException("Invalid rune " + templateId);
        }
    }

    /** Poids d'un point de l'effet, d'après cette rune. */
    public double unitWeight() {
        return (double) weight / amount;
    }
}
