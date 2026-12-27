package fr.emu129.domain.guild;

import java.util.Optional;

/** Les caractéristiques des percepteurs que la guilde améliore, avec les coûts et les plafonds du client (GU.b). */
public enum GuildCharacteristic {
    PROSPECTING('p', 100, 500, 1, 1),
    WISDOM('x', 100, 400, 1, 1),
    PODS('o', 1000, 5000, 1, 20),
    TAX_COLLECTORS('k', 0, 50, 10, 1);

    private final char code;
    private final int initial;
    private final int maximum;
    private final int cost;
    private final int step;

    GuildCharacteristic(char code, int initial, int maximum, int cost, int step) {
        this.code = code;
        this.initial = initial;
        this.maximum = maximum;
        this.cost = cost;
        this.step = step;
    }

    /** @param code la lettre du message gB */
    public static Optional<GuildCharacteristic> ofCode(char code) {
        for (GuildCharacteristic characteristic : values()) {
            if (characteristic.code == code) {
                return Optional.of(characteristic);
            }
        }
        return Optional.empty();
    }

    /** Sa valeur dans une guilde qui vient de naître. */
    public int initial() {
        return initial;
    }

    public int maximum() {
        return maximum;
    }

    /** Points que coûte une amélioration. */
    public int cost() {
        return cost;
    }

    /** Ce que rapporte une amélioration. */
    public int step() {
        return step;
    }
}
