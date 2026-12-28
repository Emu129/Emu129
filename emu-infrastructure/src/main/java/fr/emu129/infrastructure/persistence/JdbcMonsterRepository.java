package fr.emu129.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import fr.emu129.application.port.out.MonsterRepository;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.monster.Aggression;
import fr.emu129.domain.monster.ArchmonsterZone;
import fr.emu129.domain.monster.FixedMonsterGroup;
import fr.emu129.domain.monster.MapMonsterRules;
import fr.emu129.domain.monster.MonsterGrade;
import fr.emu129.domain.monster.MonsterTemplate;

/**
 * Monstres de la base monde. Les tables parlent en grades ; le domaine travaille en niveaux, que l'on
 * retrouve par jointure sur monster_grades.
 */
public final class JdbcMonsterRepository implements MonsterRepository {

    private final JdbcTemplate jdbc;
    private final TransactionTemplate transaction;

    public JdbcMonsterRepository(JdbcTemplate jdbc, TransactionTemplate transaction) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
        this.transaction = Objects.requireNonNull(transaction, "transaction");
    }

    @Override
    public int countMonsters() {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM monsters", Integer.class);
        return count == null ? 0 : count;
    }

    @Override
    public Map<Integer, MonsterTemplate> findMonsters(Collection<Integer> ids) {
        Map<Integer, MonsterTemplate> found = new HashMap<>();
        if (ids.isEmpty()) {
            return found;
        }
        String in = SqlLists.placeholders(ids);
        Map<Integer, List<Integer>> levels = new HashMap<>();
        jdbc.query("SELECT monster_id, level FROM monster_grades WHERE monster_id IN (" + in + ") ORDER BY grade",
                row -> {
                    levels.computeIfAbsent(row.getInt("monster_id"), id -> new ArrayList<>()).add(row.getInt("level"));
                },
                ids.toArray());
        jdbc.query("SELECT id, name, gfx_id, color_1, color_2, color_3 FROM monsters WHERE id IN (" + in + ")",
                row -> {
                    int id = row.getInt("id");
                    found.put(id, new MonsterTemplate(id, row.getString("name"), row.getInt("gfx_id"), colors(row),
                            levels.getOrDefault(id, List.of())));
                },
                ids.toArray());
        return found;
    }

    @Override
    public Set<Integer> findUncapturable(Collection<Integer> ids) {
        return ids.isEmpty() ? Set.of() : Set.copyOf(jdbc.queryForList("SELECT id FROM monsters WHERE capturable = FALSE "
                + "AND id IN (" + SqlLists.placeholders(ids) + ")", Integer.class, ids.toArray()));
    }

    @Override
    public Map<Integer, Aggression> findAggressions(int mapId) {
        Map<Integer, Aggression> found = new HashMap<>();
        jdbc.query("""
                SELECT m.id, m.alignment, a.distance FROM monster_aggressions a
                JOIN monsters m ON m.id = a.monster_id
                JOIN maps ON maps.id = ? AND (a.sub_area_id IS NULL OR a.sub_area_id = maps.sub_area_id)""",
                row -> {
                    found.put(row.getInt("id"), new Aggression(row.getInt("distance"),
                            Alignment.fromId(row.getInt("alignment")).orElse(Alignment.NEUTRAL)));
                },
                mapId);
        return found;
    }

    @Override
    public Optional<MapMonsterRules> findRules(int mapId) {
        List<int[]> settings = jdbc.query(
                "SELECT group_count, max_group_size FROM map_monster_spawns WHERE map_id = ?",
                (row, rowNumber) -> new int[] {row.getInt("group_count"), row.getInt("max_group_size")}, mapId);
        if (settings.isEmpty()) {
            return Optional.empty();
        }
        List<MonsterGrade> pool = jdbc.query("""
                SELECT c.monster_id, g.level FROM map_monster_candidates c
                JOIN monster_grades g ON g.monster_id = c.monster_id AND g.grade = c.grade
                WHERE c.map_id = ? ORDER BY c.position""",
                (row, rowNumber) -> new MonsterGrade(row.getInt("monster_id"), row.getInt("level")), mapId);
        return Optional.of(new MapMonsterRules(mapId, pool, settings.getFirst()[0], settings.getFirst()[1]));
    }

    @Override
    public List<FixedMonsterGroup> findFixedGroups(int mapId) {
        Map<Integer, List<FixedMonsterGroup.Member>> byCell = new LinkedHashMap<>();
        Set<Integer> motionless = new HashSet<>();
        Map<Integer, Duration> returnDelays = new HashMap<>();
        jdbc.query("""
                SELECT g.cell_id, g.motionless, g.return_seconds, m.monster_id, low.level AS min_level, high.level AS max_level
                FROM fixed_monster_groups g
                JOIN fixed_monster_group_members m ON m.group_id = g.id
                JOIN monster_grades low ON low.monster_id = m.monster_id AND low.grade = m.min_grade
                JOIN monster_grades high ON high.monster_id = m.monster_id AND high.grade = m.max_grade
                WHERE g.map_id = ? ORDER BY g.cell_id, m.position""",
                row -> {
                    byCell.computeIfAbsent(row.getInt("cell_id"), cell -> new ArrayList<>())
                            .add(new FixedMonsterGroup.Member(row.getInt("monster_id"), row.getInt("min_level"),
                                    row.getInt("max_level")));
                    if (row.getBoolean("motionless")) {
                        motionless.add(row.getInt("cell_id"));
                    }
                    int seconds = row.getInt("return_seconds");
                    if (!row.wasNull()) {
                        returnDelays.put(row.getInt("cell_id"), Duration.ofSeconds(seconds));
                    }
                },
                mapId);
        return byCell.entrySet().stream()
                .map(entry -> new FixedMonsterGroup(new MapPosition(mapId, entry.getKey()), entry.getValue(),
                        motionless.contains(entry.getKey()),
                        Optional.ofNullable(returnDelays.get(entry.getKey()))))
                .toList();
    }

    @Override
    public ArchmonsterZone findArchmonsters(int mapId) {
        Map<Integer, List<Integer>> idsByBase = new HashMap<>();
        int[] zoneId = new int[1];
        jdbc.query("""
                SELECT DISTINCT m.sub_area_id, a.base_monster_id, a.archmonster_id
                FROM map_monster_candidates c
                JOIN maps m ON m.id = c.map_id
                JOIN archmonster_bases a ON a.base_monster_id = c.monster_id
                WHERE c.map_id = ? AND c.map_id NOT IN (SELECT map_id FROM archmonster_barred_maps)
                ORDER BY a.archmonster_id""",
                row -> {
                    zoneId[0] = row.getInt("sub_area_id");
                    idsByBase.computeIfAbsent(row.getInt("base_monster_id"), id -> new ArrayList<>())
                            .add(row.getInt("archmonster_id"));
                },
                mapId);
        if (idsByBase.isEmpty()) {
            return ArchmonsterZone.NONE;
        }
        Map<Integer, MonsterTemplate> archmonsters = findMonsters(idsByBase.values().stream()
                .flatMap(List::stream).collect(Collectors.toSet()));
        Map<Integer, List<MonsterTemplate>> byBase = new HashMap<>();
        idsByBase.forEach((base, ids) -> byBase.put(base, ids.stream().map(archmonsters::get).toList()));
        return new ArchmonsterZone(zoneId[0], byBase);
    }

    /** Le pool est réécrit en entier ; chaque niveau redevient le premier grade du monstre qui l'a. */
    @Override
    public void replaceRules(MapMonsterRules rules) {
        transaction.executeWithoutResult(status -> {
            jdbc.update("DELETE FROM map_monster_candidates WHERE map_id = ?", rules.mapId());
            int updated = jdbc.update(
                    "UPDATE map_monster_spawns SET group_count = ?, max_group_size = ? WHERE map_id = ?",
                    rules.groupCount(), rules.maxGroupSize(), rules.mapId());
            if (updated == 0) {
                jdbc.update("INSERT INTO map_monster_spawns (map_id, group_count, max_group_size) VALUES (?, ?, ?)",
                        rules.mapId(), rules.groupCount(), rules.maxGroupSize());
            }
            int position = 0;
            for (MonsterGrade grade : rules.pool()) {
                int inserted = jdbc.update("""
                        INSERT INTO map_monster_candidates (map_id, position, monster_id, grade)
                        SELECT ?, ?, monster_id, MIN(grade) FROM monster_grades
                        WHERE monster_id = ? AND level = ? GROUP BY monster_id""",
                        rules.mapId(), position++, grade.monsterId(), grade.level());
                if (inserted == 0) {
                    throw new IllegalArgumentException("Monster " + grade.monsterId() + " has no level "
                            + grade.level());
                }
            }
        });
    }

    /** Format attendu par le client : trois couleurs hexadécimales, -1 pour celle du dessin. */
    private static String colors(ResultSet row) throws SQLException {
        return hex(row, "color_1") + "," + hex(row, "color_2") + "," + hex(row, "color_3");
    }

    static String hex(ResultSet row, String column) throws SQLException {
        int value = row.getInt(column);
        return row.wasNull() ? "-1" : Integer.toHexString(value);
    }
}
