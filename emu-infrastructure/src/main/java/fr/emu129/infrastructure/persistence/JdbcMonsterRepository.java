package fr.emu129.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;

import fr.emu129.application.port.out.MonsterRepository;
import fr.emu129.domain.character.MapPosition;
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

    public JdbcMonsterRepository(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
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
        jdbc.query("""
                SELECT g.cell_id, m.monster_id, low.level AS min_level, high.level AS max_level
                FROM fixed_monster_groups g
                JOIN fixed_monster_group_members m ON m.group_id = g.id
                JOIN monster_grades low ON low.monster_id = m.monster_id AND low.grade = m.min_grade
                JOIN monster_grades high ON high.monster_id = m.monster_id AND high.grade = m.max_grade
                WHERE g.map_id = ? ORDER BY g.cell_id, m.position""",
                row -> {
                    byCell.computeIfAbsent(row.getInt("cell_id"), cell -> new ArrayList<>())
                            .add(new FixedMonsterGroup.Member(row.getInt("monster_id"), row.getInt("min_level"),
                                    row.getInt("max_level")));
                },
                mapId);
        return byCell.entrySet().stream()
                .map(entry -> new FixedMonsterGroup(new MapPosition(mapId, entry.getKey()), entry.getValue()))
                .toList();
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
