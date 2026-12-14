package fr.emu129.infrastructure.persistence;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import fr.emu129.application.port.out.MonsterRepository;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.monster.FixedMonsterGroup;
import fr.emu129.domain.monster.MapMonsterRules;
import fr.emu129.domain.monster.MonsterGrade;
import fr.emu129.domain.monster.MonsterTemplate;

/** Monstres de la base monde. */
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
        jdbc.query("SELECT id, name, gfx_id, colors FROM monsters WHERE id IN (" + in + ")",
                row -> {
                    int id = row.getInt("id");
                    found.put(id, new MonsterTemplate(id, row.getString("name"), row.getInt("gfx_id"),
                            row.getString("colors"), levels.getOrDefault(id, List.of())));
                },
                ids.toArray());
        return found;
    }

    @Override
    public Optional<MapMonsterRules> findRules(int mapId) {
        List<int[]> settings = jdbc.query(
                "SELECT group_count, max_group_size FROM map_monster_rules WHERE map_id = ?",
                (row, rowNumber) -> new int[] {row.getInt("group_count"), row.getInt("max_group_size")}, mapId);
        if (settings.isEmpty()) {
            return Optional.empty();
        }
        List<MonsterGrade> pool = jdbc.query(
                "SELECT monster_id, level FROM map_monster_pool WHERE map_id = ? ORDER BY position",
                (row, rowNumber) -> new MonsterGrade(row.getInt("monster_id"), row.getInt("level")), mapId);
        return Optional.of(new MapMonsterRules(mapId, pool, settings.getFirst()[0], settings.getFirst()[1]));
    }

    @Override
    public List<FixedMonsterGroup> findFixedGroups(int mapId) {
        Map<Integer, List<FixedMonsterGroup.Member>> byCell = new LinkedHashMap<>();
        jdbc.query("""
                SELECT cell_id, monster_id, min_level, max_level FROM fixed_monster_group_members
                WHERE map_id = ? ORDER BY cell_id, position""",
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

    @Override
    public void saveMonsters(Collection<MonsterTemplate> monsters) {
        if (monsters.isEmpty()) {
            return;
        }
        List<Object[]> ids = monsters.stream().map(monster -> new Object[] {monster.id()}).toList();
        List<Object[]> grades = new ArrayList<>();
        monsters.forEach(monster -> {
            for (int grade = 0; grade < monster.levels().size(); grade++) {
                grades.add(new Object[] {monster.id(), grade + 1, monster.levels().get(grade)});
            }
        });
        transaction.executeWithoutResult(status -> {
            jdbc.batchUpdate("DELETE FROM monster_grades WHERE monster_id = ?", ids);
            jdbc.batchUpdate("DELETE FROM monsters WHERE id = ?", ids);
            jdbc.batchUpdate("INSERT INTO monsters (id, name, gfx_id, colors) VALUES (?, ?, ?, ?)",
                    monsters.stream().map(monster -> new Object[] {
                        monster.id(), monster.name(), monster.gfxId(), monster.colors()}).toList());
            jdbc.batchUpdate("INSERT INTO monster_grades (monster_id, grade, level) VALUES (?, ?, ?)", grades);
        });
    }

    @Override
    public void saveRules(Collection<MapMonsterRules> rules) {
        if (rules.isEmpty()) {
            return;
        }
        List<Object[]> ids = rules.stream().map(rule -> new Object[] {rule.mapId()}).toList();
        List<Object[]> pool = new ArrayList<>();
        rules.forEach(rule -> {
            for (int position = 0; position < rule.pool().size(); position++) {
                MonsterGrade grade = rule.pool().get(position);
                pool.add(new Object[] {rule.mapId(), position, grade.monsterId(), grade.level()});
            }
        });
        transaction.executeWithoutResult(status -> {
            jdbc.batchUpdate("DELETE FROM map_monster_pool WHERE map_id = ?", ids);
            jdbc.batchUpdate("DELETE FROM map_monster_rules WHERE map_id = ?", ids);
            jdbc.batchUpdate("INSERT INTO map_monster_rules (map_id, group_count, max_group_size) VALUES (?, ?, ?)",
                    rules.stream().map(rule -> new Object[] {
                        rule.mapId(), rule.groupCount(), rule.maxGroupSize()}).toList());
            jdbc.batchUpdate("INSERT INTO map_monster_pool (map_id, position, monster_id, level) VALUES (?, ?, ?, ?)",
                    pool);
        });
    }

    /** Un groupe par cellule : le dernier lu remplace l'éventuel précédent. */
    @Override
    public void saveFixedGroups(Collection<FixedMonsterGroup> groups) {
        Map<MapPosition, FixedMonsterGroup> byPosition = new LinkedHashMap<>();
        groups.forEach(group -> byPosition.put(group.position(), group));
        if (byPosition.isEmpty()) {
            return;
        }
        List<Object[]> members = new ArrayList<>();
        byPosition.values().forEach(group -> {
            for (int position = 0; position < group.members().size(); position++) {
                FixedMonsterGroup.Member member = group.members().get(position);
                members.add(new Object[] {group.position().mapId(), group.position().cellId(), position,
                    member.monsterId(), member.minLevel(), member.maxLevel()});
            }
        });
        transaction.executeWithoutResult(status -> {
            jdbc.batchUpdate("DELETE FROM fixed_monster_group_members WHERE map_id = ? AND cell_id = ?",
                    byPosition.keySet().stream().map(position -> new Object[] {
                        position.mapId(), position.cellId()}).toList());
            jdbc.batchUpdate("""
                    INSERT INTO fixed_monster_group_members (map_id, cell_id, position, monster_id, min_level,
                                                             max_level)
                    VALUES (?, ?, ?, ?, ?, ?)""", members);
        });
    }
}
