package fr.emu129.protocol.outgoing;

/**
 * Valeurs de base de la fiche de caractéristiques (As). Tout ce qui n'est pas ici
 * (équipement, dons, bonus, résistances) vaut 0 pour l'instant.
 *
 * @param experienceCeiling expérience du niveau suivant, -1 au niveau maximal
 */
public record CharacteristicsSheet(long experience, long experienceFloor, long experienceCeiling, long kamas,
                                   int characteristicPoints, int spellPoints, int life, int maxLife, int energy,
                                   int maxEnergy, int initiative, int prospection, int actionPoints,
                                   int movementPoints, int summons) {
}
