package fr.emu129.protocol.outgoing;

/**
 * Ce que GM montre d'un combattant en plus de son apparence : vie, PA et PM, résistances en pourcentage,
 * esquives et équipe (0 ou 1).
 */
public record FighterStats(int life, int actionPoints, int movementPoints, int neutral, int earth, int fire,
                           int water, int air, int dodgeActionPoints, int dodgeMovementPoints, int team) {
}
