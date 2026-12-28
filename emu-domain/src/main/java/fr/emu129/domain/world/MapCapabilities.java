package fr.emu129.domain.world;

/**
 * Ce qu'une carte interdit, tel que le client 1.29.1 le lit dans son fichier (entier « capabilities ») :
 * chaque bit levé interdit une action.
 */
public record MapCapabilities(int value) {

    /** Carte qui n'interdit rien. */
    public static final MapCapabilities NONE = new MapCapabilities(0);

    static final int NO_CHALLENGE = 1;
    static final int NO_AGGRESSION = 2;
    static final int NO_SAVE_POINT = 4;
    static final int NO_TELEPORT = 8;
    /** Que le client 1.29 ne lit pas ; numéro des émulateurs. */
    static final int NO_PRISM = 64;

    public MapCapabilities {
        if (value < 0) {
            throw new IllegalArgumentException("Invalid map capabilities: " + value);
        }
    }

    /** Potion de rappel, potions de cité… */
    public boolean allowsTeleport() {
        return (value & NO_TELEPORT) == 0;
    }

    public boolean allowsChallenge() {
        return (value & NO_CHALLENGE) == 0;
    }

    public boolean allowsAggression() {
        return (value & NO_AGGRESSION) == 0;
    }

    public boolean allowsPrism() {
        return (value & NO_PRISM) == 0;
    }

    public boolean allowsSavePoint() {
        return (value & NO_SAVE_POINT) == 0;
    }
}
