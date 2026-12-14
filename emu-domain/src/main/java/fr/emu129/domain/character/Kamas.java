package fr.emu129.domain.character;

/** Monnaie du jeu. */
public record Kamas(long amount) {

    public static final Kamas ZERO = new Kamas(0);

    public Kamas {
        if (amount < 0) {
            throw new IllegalArgumentException("Kamas cannot be negative: " + amount);
        }
    }

    /** Jamais au-delà de {@link Long#MAX_VALUE}. */
    public Kamas plus(long gained) {
        if (gained < 0) {
            throw new IllegalArgumentException("Use minus to spend kamas: " + gained);
        }
        long sum = amount + gained;
        return new Kamas(sum < amount ? Long.MAX_VALUE : sum);
    }

    /** Jamais en dessous de zéro. */
    public Kamas minus(long spent) {
        if (spent < 0) {
            throw new IllegalArgumentException("Use plus to gain kamas: " + spent);
        }
        return new Kamas(Math.max(0, amount - spent));
    }
}
