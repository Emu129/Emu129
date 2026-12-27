package fr.emu129.application.port.in.guild;

/**
 * En tête de la liste des percepteurs.
 *
 * @param hired    percepteurs posés
 * @param maximum  ce que permettent les améliorations de la guilde
 * @param hireCost kamas que coûte la pose du suivant
 */
public record TaxCollectorCount(int hired, int maximum, int hireCost) {
}
