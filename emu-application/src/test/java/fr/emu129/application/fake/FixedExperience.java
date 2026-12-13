package fr.emu129.application.fake;

import java.util.HashMap;
import java.util.Map;

import fr.emu129.application.port.out.ExperienceRepository;
import fr.emu129.domain.character.ExperienceTable;

/** Table simple : le niveau n demande (n - 1) × 1000 points d'expérience, jusqu'au palier 201. */
public final class FixedExperience implements ExperienceRepository {

    private ExperienceTable table;

    public FixedExperience() {
        Map<Integer, Long> floors = new HashMap<>();
        for (int level = 1; level <= 201; level++) {
            floors.put(level, floorOf(level));
        }
        table = ExperienceTable.of(floors);
    }

    public static long floorOf(int level) {
        return (level - 1) * 1000L;
    }

    @Override
    public ExperienceTable load() {
        return table;
    }

    @Override
    public void save(ExperienceTable newTable) {
        table = newTable;
    }
}
