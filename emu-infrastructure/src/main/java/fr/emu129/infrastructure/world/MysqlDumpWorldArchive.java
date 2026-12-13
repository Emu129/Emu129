package fr.emu129.infrastructure.world;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import fr.emu129.application.port.out.WorldArchive;
import fr.emu129.domain.character.ExperienceTable;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.Teleporter;

/** Archive du monde au format d'export MySQL des émulateurs 1.29 (tables maps et experience). */
public final class MysqlDumpWorldArchive implements WorldArchive {

    private static final Logger LOGGER = LoggerFactory.getLogger(MysqlDumpWorldArchive.class);
    private static final int COORDINATE_PARTS = 3;
    private static final int TELEPORT_ACTION = 0;
    private static final int ON_STOP_EVENT = 1;
    private static final String NO_CONDITION = "-1";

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

    /**
     * Table scripted_cells : seules les téléportations sans condition, déclenchées à l'arrêt sur la
     * cellule (action 0, événement 1), sont reprises. Les autres actions viendront avec leurs systèmes.
     */
    @Override
    public void readTeleporters(Consumer<Teleporter> consumer) {
        int[] skipped = {0};
        reader.readTable("scripted_cells", row -> {
            Optional<Teleporter> teleporter = toTeleporter(row);
            if (teleporter.isPresent()) {
                consumer.accept(teleporter.get());
            } else {
                skipped[0]++;
            }
        });
        if (skipped[0] > 0) {
            LOGGER.info("{} scripted cells skipped (conditions or actions not supported yet)", skipped[0]);
        }
    }

    private static Optional<Teleporter> toTeleporter(MysqlDumpReader.Row row) {
        String condition = row.text("Conditions").trim();
        if (row.integer("ActionID") != TELEPORT_ACTION || row.integer("EventID") != ON_STOP_EVENT
                || !(condition.isEmpty() || NO_CONDITION.equals(condition))) {
            return Optional.empty();
        }
        String[] target = row.text("ActionsArgs").split(",");
        try {
            if (target.length >= 2) {
                return Optional.of(new Teleporter(
                        new MapPosition(row.integer("MapID"), row.integer("CellID")),
                        new MapPosition(Integer.parseInt(target[0].trim()), Integer.parseInt(target[1].trim()))));
            }
        } catch (IllegalArgumentException e) {
            LOGGER.debug("Unreadable teleporter {}", row.values());
        }
        return Optional.empty();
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
