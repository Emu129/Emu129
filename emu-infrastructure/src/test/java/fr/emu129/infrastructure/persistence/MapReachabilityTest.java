package fr.emu129.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;
import org.sqlite.SQLiteDataSource;

/**
 * Chaque soleil (la case dessinée pour changer de carte) mène quelque part, et chaque carte se rejoint à pied, en zaap ou
 * par un personnage. Les cartes laissées de côté exprès sont listées, avec leur raison, dans
 * {@code tools/map_links/unreachable_maps.csv}.
 */
class MapReachabilityTest {

    private static final Path UNREACHABLE_MAPS = Path.of("..", "tools", "map_links", "unreachable_maps.csv");
    private static final String ALPHABET = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_";
    private static final int CELL_LENGTH = 10;
    /** Dessins de soleil du client. */
    private static final Set<Integer> SUNS = Set.of(1029, 1030, 4088);
    /** Soleils devant un gardien de donjon : c'est lui qui fait entrer, contre la clef. */
    private static final Set<String> GATES = Set.of("749:401", "1130:208", "9127:177");
    /** Cartes où arrivent les nouveaux personnages. */
    private static final List<Integer> STARTS = List.of(7411, 10298, 10299, 10300);

    @TempDir
    static Path directory;

    private static JdbcTemplate jdbc;
    private static Set<Integer> setAside;
    private static Map<Integer, String> cellsByMap;

    @BeforeAll
    static void migrateDatabase() throws IOException {
        SQLiteDataSource dataSource = new SQLiteDataSource();
        dataSource.setUrl("jdbc:sqlite:" + directory.resolve("world.db"));
        Flyway.configure().dataSource(dataSource).locations("classpath:db/world").load().migrate();
        jdbc = new JdbcTemplate(dataSource);
        cellsByMap = new HashMap<>();
        jdbc.query("SELECT id, cells FROM maps", row -> {
            cellsByMap.put(row.getInt(1), row.getString(2));
        });
        try (var lines = Files.lines(UNREACHABLE_MAPS)) {
            setAside = lines.skip(1).map(line -> Integer.valueOf(line.substring(0, line.indexOf(','))))
                    .collect(Collectors.toSet());
        }
    }

    @Test
    void everySunLeadsSomewhere() {
        Set<String> exits = new HashSet<>(jdbc.queryForList("SELECT map_id || ':' || cell_id FROM map_exits",
                String.class));
        List<String> lost = new ArrayList<>();
        cellsByMap.forEach((map, cells) -> {
            if (!setAside.contains(map)) {
                suns(cells).stream().map(cell -> map + ":" + cell)
                        .filter(sun -> !exits.contains(sun) && !GATES.contains(sun)).forEach(lost::add);
            }
        });

        assertThat(lost).as("soleils sans destination (carte:case)").isEmpty();
    }

    @Test
    void everyMapCanBeReached() {
        Set<Integer> reached = reachedMaps();

        assertThat(cellsByMap.keySet().stream().filter(map -> !reached.contains(map) && !setAside.contains(map)).sorted())
                .as("cartes où personne ne peut aller").isEmpty();
        assertThat(setAside.stream().filter(reached::contains).sorted())
                .as("cartes dites inaccessibles qui ne le sont plus : les retirer de la liste").isEmpty();
    }

    private static Set<Integer> reachedMaps() {
        Map<Integer, List<Integer>> links = new HashMap<>();
        jdbc.query("""
                SELECT map_id, target_map_id FROM map_exits
                UNION SELECT map_id, inside_map_id FROM house_doors WHERE inside_map_id IS NOT NULL
                UNION SELECT map_id, target_map_id FROM dungeon_rooms
                UNION SELECT map_id, target_map_id FROM dialog_passages
                UNION SELECT entrance_map_id, first_room_map_id FROM dungeons""", row -> {
            links.computeIfAbsent(row.getInt(1), map -> new ArrayList<>()).add(row.getInt(2));
        });
        Deque<Integer> toVisit = new ArrayDeque<>(jdbc.queryForList("""
                SELECT map_id FROM waypoints UNION SELECT map_id FROM zaapis UNION SELECT map_id FROM phoenix_statues
                UNION SELECT map_id FROM dialog_answer_effects WHERE map_id IS NOT NULL""", Integer.class));
        toVisit.addAll(STARTS);
        Set<Integer> reached = new HashSet<>(toVisit);
        while (!toVisit.isEmpty()) {
            links.getOrDefault(toVisit.poll(), List.of()).stream().filter(reached::add).forEach(toVisit::add);
        }
        return reached;
    }

    private static Collection<Integer> suns(String cells) {
        List<Integer> suns = new ArrayList<>();
        for (int cell = 0; cell < cells.length() / CELL_LENGTH; cell++) {
            int offset = cell * CELL_LENGTH;
            int ground = ((value(cells, offset) & 4) << 11) + ((value(cells, offset + 4) & 1) << 12)
                    + (value(cells, offset + 5) << 6) + value(cells, offset + 6);
            int object = ((value(cells, offset) & 2) << 12) + ((value(cells, offset + 7) & 1) << 12)
                    + (value(cells, offset + 8) << 6) + value(cells, offset + 9);
            if (SUNS.contains(ground) || SUNS.contains(object)) {
                suns.add(cell);
            }
        }
        return suns;
    }

    private static int value(String cells, int index) {
        return ALPHABET.indexOf(cells.charAt(index));
    }
}
