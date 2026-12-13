package fr.emu129.domain.character;

import java.util.Objects;


/** Expérience accumulée et points à répartir (caractéristiques, sorts). */
public record Progress(long experience, int characteristicPoints, int spellPoints) {

    /** Points de caractéristiques gagnés à chaque niveau. */
    public static final int CHARACTERISTIC_POINTS_PER_LEVEL = 5;
    /** Points de sorts gagnés à chaque niveau. */
    public static final int SPELL_POINTS_PER_LEVEL = 1;

    public Progress {
        if (experience < 0 || characteristicPoints < 0 || spellPoints < 0) {
            throw new IllegalArgumentException("Negative progress: " + experience + "/" + characteristicPoints
                    + "/" + spellPoints);
        }
    }

    /** Progression d'un personnage qui arrive directement à ce niveau, sans avoir rien dépensé. */
    public static Progress startingAt(Level level, ExperienceTable experienceTable) {
        Objects.requireNonNull(level, "level");
        Objects.requireNonNull(experienceTable, "experienceTable");
        int gainedLevels = level.value() - Level.MIN;
        return new Progress(experienceTable.floorOf(level), gainedLevels * CHARACTERISTIC_POINTS_PER_LEVEL,
                gainedLevels * SPELL_POINTS_PER_LEVEL);
    }
}
