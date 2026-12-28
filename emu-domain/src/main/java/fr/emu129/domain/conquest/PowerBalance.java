package fr.emu129.domain.conquest;

import fr.emu129.domain.alignment.Alignment;

/** Joueurs de chaque cité qui montrent leurs ailes, dans le monde ou dans une zone. */
public record PowerBalance(int bonta, int brakmar) {

    private static final int PERCENT = 100;
    private static final int EVEN = 50;

    public PowerBalance {
        if (bonta < 0 || brakmar < 0) {
            throw new IllegalArgumentException("Invalid balance: " + bonta + " to " + brakmar);
        }
    }

    /** Part de ce camp, de 0 à 100 ; la moitié s'il n'y a personne. */
    public int shareOf(Alignment alignment) {
        int total = bonta + brakmar;
        return total == 0 ? EVEN : PERCENT * alliesOf(alignment) / total;
    }

    /** Les ennemis y sont plus nombreux que les siens. */
    public boolean isAgainst(Alignment alignment) {
        return alliesOf(alignment) < bonta + brakmar - alliesOf(alignment);
    }

    private int alliesOf(Alignment alignment) {
        return switch (alignment) {
            case BONTA -> bonta;
            case BRAKMAR -> brakmar;
            case NEUTRAL, MERCENARY -> 0;
        };
    }
}
