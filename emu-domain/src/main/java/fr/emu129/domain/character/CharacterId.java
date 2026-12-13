package fr.emu129.domain.character;

/** Identifiant technique d'un personnage. */
public record CharacterId(long value) {

    public CharacterId {
        if (value <= 0) {
            throw new IllegalArgumentException("Character id must be positive: " + value);
        }
    }
}
