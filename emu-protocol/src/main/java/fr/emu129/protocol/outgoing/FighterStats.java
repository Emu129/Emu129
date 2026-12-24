package fr.emu129.protocol.outgoing;

/**
 * Ce que GM montre d'un combattant en plus de son apparence : vie, PA et PM, résistances en pourcentage,
 * esquives et équipe (0 ou 1).
 */
public record FighterStats(int life, int actionPoints, int movementPoints, int neutral, int earth, int fire,
                           int water, int air, int dodgeActionPoints, int dodgeMovementPoints, int team,
                           FixedResistances fixed) {

    /** Dommages retirés à chaque coup, par élément. */
    public record FixedResistances(int neutral, int earth, int fire, int water, int air) {

        public static final FixedResistances NONE = new FixedResistances(0, 0, 0, 0, 0);

        String encode() {
            return neutral + "," + earth + ',' + fire + ',' + water + ',' + air;
        }
    }
}
