package fr.emu129.infrastructure.persistence;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.jdbc.core.JdbcTemplate;

import fr.emu129.application.port.out.EventRepository;
import fr.emu129.domain.calendar.LuckyMask;
import fr.emu129.domain.calendar.MonsterReplacement;
import fr.emu129.domain.calendar.WorldEvent;

/** Événements de la base monde (tables event_monsters, monster_curses et event_masks). */
public final class JdbcEventRepository implements EventRepository {

    private final JdbcTemplate jdbc;

    public JdbcEventRepository(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public List<MonsterReplacement> findReplacements(WorldEvent event) {
        return jdbc.query("""
                SELECT sub_area_id, monster_id, replacement_id FROM event_monsters
                WHERE event = ? ORDER BY sub_area_id, monster_id""",
                (row, rowNumber) -> new MonsterReplacement(row.getInt("sub_area_id"), row.getInt("monster_id"),
                        row.getInt("replacement_id")), event.name());
    }

    @Override
    public Map<Integer, Integer> findCurses() {
        Map<Integer, Integer> curses = new HashMap<>();
        jdbc.query("SELECT monster_id, item_template_id FROM monster_curses",
                row -> {
                    curses.put(row.getInt("monster_id"), row.getInt("item_template_id"));
                });
        return curses;
    }

    @Override
    public List<LuckyMask> findMasks() {
        return jdbc.query("""
                SELECT item_template_id, event, gift_template_id, one_in FROM event_masks
                ORDER BY item_template_id""",
                (row, rowNumber) -> new LuckyMask(row.getInt("item_template_id"),
                        WorldEvent.valueOf(row.getString("event")), row.getInt("gift_template_id"),
                        row.getInt("one_in")));
    }

    @Override
    public Map<Integer, List<Integer>> findWanderers(WorldEvent event) {
        Map<Integer, List<Integer>> maps = new HashMap<>();
        jdbc.query("""
                SELECT w.monster_id, m.id FROM event_wanderers w
                JOIN maps m ON m.sub_area_id = w.sub_area_id
                JOIN map_monster_spawns s ON s.map_id = m.id AND s.group_count > 0
                WHERE w.event = ? ORDER BY w.monster_id, m.id""",
                row -> {
                    maps.computeIfAbsent(row.getInt("monster_id"), monster -> new ArrayList<>()).add(row.getInt("id"));
                }, event.name());
        return maps;
    }
}
