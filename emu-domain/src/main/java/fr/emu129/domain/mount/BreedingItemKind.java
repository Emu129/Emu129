package fr.emu129.domain.mount;

/** Ce que travaille un objet d'élevage, et la part de sa résistance maximale qu'il donne à chaque usage. */
public enum BreedingItemKind {
    /** Baffeur : baisse la sérénité. */
    SLAPPER(100),
    /** Caresseur : augmente la sérénité. */
    STROKER(100),
    /** Foudroyeur : augmente l'endurance d'une dragodinde agressive. */
    LIGHTNING_THROWER(100),
    /** Dragofesse : augmente l'amour d'une dragodinde sereine. */
    DRAGOBUTT(100),
    /** Abreuvoir : augmente la maturité d'une dragodinde à l'humeur équilibrée. */
    DRINKING_TROUGH(500),
    /** Mangeoire : redonne de l'énergie. */
    MANGER(500);

    private final int divisor;

    BreedingItemKind(int divisor) {
        this.divisor = divisor;
    }

    int gainOf(int durability) {
        return Math.max(1, durability / divisor);
    }
}
