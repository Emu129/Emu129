package fr.emu129.domain.character;

/** Monnaie du jeu. */
public record Kamas(long amount) {

    public static final Kamas ZERO = new Kamas(0);

    public Kamas {
        if (amount < 0) {
            throw new IllegalArgumentException("Kamas cannot be negative: " + amount);
        }
    }
}
