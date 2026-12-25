package fr.emu129.domain.character;

/**
 * Un sort connu et sa place dans la barre de sorts.
 *
 * @param position case de la barre (1 à 28), ou 0 si le sort n'y est pas
 */
public record SpellSlot(int spellId, int level, int position) {

    public static final int NOT_IN_BAR = 0;

    public SpellSlot {
        if (spellId < 1 || level < 1 || position < 0) {
            throw new IllegalArgumentException("Invalid spell slot: " + spellId + "/" + level + "/" + position);
        }
    }
}
