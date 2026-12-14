package fr.emu129.domain.item;

/** Identifiant d'un objet possédé par un personnage. */
public record ItemId(long value) {

    public ItemId {
        if (value <= 0) {
            throw new IllegalArgumentException("Item id must be positive: " + value);
        }
    }
}
