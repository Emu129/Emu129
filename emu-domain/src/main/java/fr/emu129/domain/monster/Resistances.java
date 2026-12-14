package fr.emu129.domain.monster;

/**
 * Résistances d'un combattant en pourcentage (négatives : faiblesse), et ses esquives des retraits de PA et
 * de PM.
 */
public record Resistances(int neutral, int earth, int fire, int water, int air, int dodgeActionPoints,
                          int dodgeMovementPoints) {

    public static final Resistances NONE = new Resistances(0, 0, 0, 0, 0, 0, 0);
}
