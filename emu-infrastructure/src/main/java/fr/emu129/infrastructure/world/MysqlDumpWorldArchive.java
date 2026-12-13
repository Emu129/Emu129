package fr.emu129.infrastructure.world;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import fr.emu129.application.port.out.WorldArchive;
import fr.emu129.domain.character.ExperienceTable;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;

/** Archive du monde au format d'export MySQL des émulateurs 1.29 (tables maps et experience). */
public final class MysqlDumpWorldArchive implements WorldArchive {

    private static final Logger LOGGER = LoggerFactory.getLogger(MysqlDumpWorldArchive.class);
    private static final int COORDINATE_PARTS = 3;

    private final Path dump;
    private final MysqlDumpReader reader;

    public MysqlDumpWorldArchive(Path dump) {
        this.dump = Objects.requireNonNull(dump, "dump").toAbsolutePath().normalize();
        this.reader = new MysqlDumpReader(this.dump);
    }

    @Override
    public boolean isAvailable() {
        return Files.isRegularFile(dump);
    }

    @Override
    public String description() {
        return dump.toString();
    }

    @Override
    public ExperienceTable readExperience() {
        Map<Integer, Long> floors = new HashMap<>();
        reader.readTable("experience", row -> floors.put(row.integer("lvl"), row.longInteger("perso")));
        repairDecreasingLevels(floors);
        return ExperienceTable.of(floors);
    }

    /**
     * Certains exports contiennent une coquille (ex. niveau 151 plus bas que le 150) : la valeur fautive
     * est remplacée par le milieu de ses deux voisins, et signalée.
     */
    static void repairDecreasingLevels(Map<Integer, Long> floors) {
        for (int level = 2; floors.containsKey(level + 1); level++) {
            Long previous = floors.get(level - 1);
            Long current = floors.get(level);
            Long next = floors.get(level + 1);
            if (previous != null && current != null && current < previous && next > previous) {
                long repaired = previous + (next - previous) / 2;
                LOGGER.warn("Experience of level {} ({}) is lower than level {}: replaced by {}", level, current,
                        level - 1, repaired);
                floors.put(level, repaired);
            }
        }
    }

    @Override
    public void readMaps(Consumer<GameMap> consumer) {
        reader.readTable("maps", row -> consumer.accept(new GameMap(
                row.integer("id"),
                row.text("date"),
                row.text("key"),
                row.integer("width"),
                row.integer("heigth"),
                coordinates(row.integer("id"), row.text("mappos")),
                row.text("mapData"))));
    }

    /** « x,y,sous-zone » ; une valeur illisible donne des coordonnées inconnues. */
    private static MapCoordinates coordinates(int mapId, String text) {
        String[] parts = text.split(",");
        try {
            if (parts.length == COORDINATE_PARTS) {
                return new MapCoordinates(Integer.parseInt(parts[0].trim()), Integer.parseInt(parts[1].trim()),
                        Integer.parseInt(parts[2].trim()));
            }
        } catch (NumberFormatException e) {
            LOGGER.debug("Unreadable coordinates '{}' for map {}", text, mapId);
        }
        return MapCoordinates.UNKNOWN;
    }
}
