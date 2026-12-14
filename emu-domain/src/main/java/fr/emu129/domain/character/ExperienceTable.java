package fr.emu129.domain.character;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.OptionalLong;


/**
 * Expérience requise pour atteindre chaque niveau. Une table vide (base monde sans expérience)
 * répond 0 partout, ce qui garde le serveur utilisable.
 */
public final class ExperienceTable {

    private static final ExperienceTable EMPTY = new ExperienceTable(new long[0]);

    /** floors[i] = expérience minimale du niveau i + 1. */
    private final long[] floors;

    private ExperienceTable(long[] floors) {
        this.floors = floors;
    }

    public static ExperienceTable empty() {
        return EMPTY;
    }

    /**
     * @param floorsByLevel expérience minimale par niveau, de 1 sans trou ; le niveau 201 éventuel
     *                      sert de plafond au niveau 200
     */
    public static ExperienceTable of(Map<Integer, Long> floorsByLevel) {
        long[] floors = new long[floorsByLevel.size()];
        for (int level = 1; level <= floors.length; level++) {
            Long floor = floorsByLevel.get(level);
            if (floor == null) {
                throw new IllegalArgumentException("Missing experience for level " + level);
            }
            if (level > 1 && floor < floors[level - 2]) {
                throw new IllegalArgumentException("Experience decreases at level " + level);
            }
            floors[level - 1] = floor;
        }
        return new ExperienceTable(floors);
    }

    /** Expérience minimale par niveau, de 1 au dernier palier connu. */
    public Map<Integer, Long> floorsByLevel() {
        Map<Integer, Long> result = new LinkedHashMap<>();
        for (int level = 1; level <= floors.length; level++) {
            result.put(level, floors[level - 1]);
        }
        return result;
    }

    public boolean isEmpty() {
        return floors.length == 0;
    }

    /** Nombre de paliers connus (niveau 201 compris s'il existe). */
    public int size() {
        return floors.length;
    }

    /** Expérience minimale du niveau. */
    public long floorOf(Level level) {
        return floorAt(level.value()).orElse(0);
    }

    /** Le niveau atteint avec cette expérience, entre 1 et le niveau maximal. */
    public Level levelFor(long experience) {
        int level = Level.MIN;
        while (level < Level.MAX && level < floors.length && floors[level] <= experience) {
            level++;
        }
        return new Level(level);
    }

    /** Expérience du niveau suivant, ou -1 au niveau maximal. */
    public long ceilingOf(Level level) {
        return floorAt(level.value() + 1).orElse(-1);
    }

    private OptionalLong floorAt(int level) {
        return level >= 1 && level <= floors.length ? OptionalLong.of(floors[level - 1]) : OptionalLong.empty();
    }

    @Override
    public String toString() {
        return "ExperienceTable" + Arrays.toString(Arrays.copyOf(floors, Math.min(floors.length, 3))) + "…";
    }
}
