package fr.emu129.infrastructure.persistence;

/**
 * Butins de monster_drops qui comptent, selon le réglage {@code emu.drops.all-items}. Combats et encyclopédies lisent
 * la table avec la même portée : on voit ce qui peut tomber, ni plus ni moins.
 */
public enum DropScope {

    /** Le butin de la 1.29 seulement. */
    PERMANENT("availability = 'PERMANENT'"),
    /** Le même, et tous les équipements sur les monstres de leur niveau, comme sur Temporis. */
    ALL_ITEMS("availability IN ('PERMANENT', 'ALL_ITEMS')");

    private final String condition;

    DropScope(String condition) {
        this.condition = condition;
    }

    public static DropScope of(boolean allItems) {
        return allItems ? ALL_ITEMS : PERMANENT;
    }

    /** Condition SQL à mettre dans le WHERE d'une lecture de monster_drops. */
    String condition() {
        return condition;
    }
}
