package fr.emu129.domain.character;

/** Points à répartir gagnés à chaque niveau. */
public record LevelGains(int characteristicPoints, int spellPoints) {

    /** Ceux de la 1.29. */
    public static final LevelGains CLASSIC = new LevelGains(5, 1);

    public LevelGains {
        if (characteristicPoints < 0 || spellPoints < 0) {
            throw new IllegalArgumentException("Negative level gains: " + characteristicPoints + "/" + spellPoints);
        }
    }
}
