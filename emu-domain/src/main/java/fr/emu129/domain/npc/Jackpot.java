package fr.emu129.domain.npc;

/**
 * Cagnotte d'une roue, tirée par le serveur ; le client ne montre que l'un ou l'autre scénario.
 *
 * @param answerId       réponse de PNJ qui fait tourner la roue ; elle désigne aussi la cagnotte
 * @param oneIn          on gagne une fois sur ce nombre
 * @param lostScenarioId scénario du client quand la roue perd
 * @param wonScenarioId  scénario du client quand elle gagne
 * @param startKamas     cagnotte au départ, et après chaque gagnant
 * @param increase       kamas que chaque partie perdue y ajoute
 * @param finalCellId    cellule où le scénario laisse le joueur
 */
public record Jackpot(int answerId, int oneIn, int lostScenarioId, int wonScenarioId, long startKamas, long increase,
                      int finalCellId) {

    public Jackpot {
        if (oneIn <= 0 || startKamas < 0 || increase < 0) {
            throw new IllegalArgumentException("Invalid jackpot: 1 in " + oneIn + ", " + startKamas + " + " + increase);
        }
    }
}
