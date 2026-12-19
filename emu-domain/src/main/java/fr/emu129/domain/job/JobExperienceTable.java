package fr.emu129.domain.job;

import java.util.List;

/** Expérience minimale de chaque niveau de métier, du niveau 1 au niveau 100. */
public final class JobExperienceTable {

    private final List<Long> floors;

    /** @param floors expérience minimale des niveaux 1, 2, 3… dans l'ordre */
    public JobExperienceTable(List<Long> floors) {
        if (floors.isEmpty() || floors.getFirst() != 0) {
            throw new IllegalArgumentException("The first job level starts at 0 experience");
        }
        for (int index = 1; index < floors.size(); index++) {
            if (floors.get(index) < floors.get(index - 1)) {
                throw new IllegalArgumentException("Job experience must grow with the level");
            }
        }
        this.floors = List.copyOf(floors);
    }

    public int maxLevel() {
        return Math.min(floors.size(), CharacterJob.MAX_LEVEL);
    }

    /** Expérience minimale du niveau. */
    public long floorOf(int level) {
        return floors.get(Math.clamp(level, 1, maxLevel()) - 1);
    }

    /** Expérience à atteindre pour passer au niveau suivant ; celle du niveau pour le dernier niveau. */
    public long ceilingOf(int level) {
        return floorOf(Math.min(level + 1, maxLevel()));
    }

    /** Niveau atteint avec cette expérience. */
    public int levelFor(long experience) {
        int level = 1;
        while (level < maxLevel() && experience >= floorOf(level + 1)) {
            level++;
        }
        return level;
    }
}
