package fr.emu129.infrastructure.persistence;

import java.util.Objects;

import org.springframework.jdbc.core.JdbcTemplate;

import fr.emu129.application.port.out.EventGuideSource;
import fr.emu129.domain.calendar.WorldEvent;

/** Ce qu'on trouve pendant un événement, d'après les tables event_* de la base monde. */
public final class JdbcEventGuideSource implements EventGuideSource {

    private final JdbcTemplate jdbc;

    public JdbcEventGuideSource(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public Guide load(WorldEvent event) {
        String name = event.name();
        return new Guide(
                jdbc.queryForList("""
                        SELECT replacement_id FROM event_monsters WHERE event = ?
                        UNION SELECT monster_id FROM event_wanderers WHERE event = ?
                        UNION SELECT egg_id FROM event_clutches WHERE event = ?
                        UNION SELECT monster_id FROM event_sleepers WHERE event = ? ORDER BY 1""",
                        Integer.class, name, name, name, name),
                jdbc.queryForList("""
                        SELECT item_template_id FROM event_masks WHERE event = ?
                        UNION SELECT gift_template_id FROM event_masks WHERE event = ?
                        UNION SELECT d.item_template_id FROM monster_drops d
                              JOIN event_wanderers w ON w.monster_id = d.monster_id
                              WHERE w.event = ? AND d.availability = 'PERMANENT'
                        UNION SELECT d.item_template_id FROM monster_drops d
                              JOIN event_sleepers s ON s.monster_id = d.monster_id
                              WHERE s.event = ? AND d.availability = 'PERMANENT'
                        UNION SELECT d.item_template_id FROM monster_drops d
                              JOIN event_monsters m ON m.replacement_id = d.monster_id
                              WHERE m.event = ? AND d.availability = 'PERMANENT' AND NOT EXISTS (
                                  SELECT 1 FROM monster_drops usual WHERE usual.monster_id = m.monster_id
                                  AND usual.item_template_id = d.item_template_id)
                        ORDER BY 1""", Integer.class, name, name, name, name, name),
                jdbc.query("""
                        SELECT t.name, m.x, m.y, CASE WHEN s.name LIKE '//%' THEN a.name ELSE s.name END AS place
                        FROM event_npcs e JOIN npc_templates t ON t.id = e.template_id
                        JOIN maps m ON m.id = e.map_id JOIN sub_areas s ON s.id = m.sub_area_id
                        JOIN areas a ON a.id = s.area_id
                        WHERE e.event = ? ORDER BY t.name""",
                        (row, index) -> new VisitorRow(row.getString("name"), row.getString("place"), row.getInt("x"),
                                row.getInt("y")), name));
    }
}
