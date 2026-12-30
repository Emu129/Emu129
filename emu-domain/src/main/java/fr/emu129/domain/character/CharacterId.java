package fr.emu129.domain.character;

/** Identifiant technique d'un personnage. */
public record CharacterId(long value) {

    /**
     * À partir d'ici, ce sont des bots : ils ne vivent qu'en mémoire, et la base, qui numérote de un en un, n'y arrive
     * jamais. La valeur tient sur 31 bits, comme les identifiants que lit le client.
     */
    public static final long FIRST_BOT = 1_900_000_000L;

    public CharacterId {
        if (value <= 0) {
            throw new IllegalArgumentException("Character id must be positive: " + value);
        }
    }

    /** Un personnage que le serveur fait vivre lui-même : aucun joueur derrière, et rien à sauvegarder. */
    public boolean isBot() {
        return value >= FIRST_BOT;
    }
}
