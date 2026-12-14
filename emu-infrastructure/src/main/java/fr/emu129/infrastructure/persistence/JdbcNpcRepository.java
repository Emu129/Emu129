package fr.emu129.infrastructure.persistence;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import fr.emu129.application.port.out.NpcRepository;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.npc.NpcTemplate;
import fr.emu129.domain.world.Orientation;

/** PNJ de la base monde. */
public final class JdbcNpcRepository implements NpcRepository {

    private final JdbcTemplate jdbc;
    private final TransactionTemplate transaction;

    public JdbcNpcRepository(JdbcTemplate jdbc, TransactionTemplate transaction) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
        this.transaction = Objects.requireNonNull(transaction, "transaction");
    }

    @Override
    public int countSpawns() {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM npc_spawns", Integer.class);
        return count == null ? 0 : count;
    }

    @Override
    public List<NpcSpawn> findSpawnsOn(int mapId) {
        return jdbc.query("""
                SELECT cell_id, template_id, orientation FROM npc_spawns WHERE map_id = ? ORDER BY cell_id""",
                (row, rowNumber) -> new NpcSpawn(row.getInt("template_id"),
                        new MapPosition(mapId, row.getInt("cell_id")),
                        Orientation.fromId(row.getInt("orientation")).orElse(Orientation.DEFAULT)),
                mapId);
    }

    @Override
    public Map<Integer, NpcTemplate> findTemplates(Collection<Integer> ids) {
        Map<Integer, NpcTemplate> found = new HashMap<>();
        if (ids.isEmpty()) {
            return found;
        }
        jdbc.query("SELECT * FROM npc_templates WHERE id IN (" + SqlLists.placeholders(ids) + ")",
                row -> {
                    NpcTemplate template = new NpcTemplate(row.getInt("id"), row.getInt("gfx_id"),
                            row.getInt("scale_x"), row.getInt("scale_y"), row.getInt("gender"),
                            row.getInt("primary_color"), row.getInt("secondary_color"), row.getInt("tertiary_color"),
                            row.getString("accessories"), row.getInt("extra_clip"), row.getInt("custom_artwork"));
                    found.put(template.id(), template);
                },
                ids.toArray());
        return found;
    }

    @Override
    public void saveTemplates(Collection<NpcTemplate> templates) {
        if (templates.isEmpty()) {
            return;
        }
        transaction.executeWithoutResult(status -> {
            jdbc.batchUpdate("DELETE FROM npc_templates WHERE id = ?",
                    templates.stream().map(template -> new Object[] {template.id()}).toList());
            jdbc.batchUpdate("""
                    INSERT INTO npc_templates (id, gfx_id, scale_x, scale_y, gender, primary_color, secondary_color,
                                               tertiary_color, accessories, extra_clip, custom_artwork)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""",
                    templates.stream().map(template -> new Object[] {
                        template.id(), template.gfxId(), template.scaleX(), template.scaleY(), template.gender(),
                        template.primaryColor(), template.secondaryColor(), template.tertiaryColor(),
                        template.accessories(), template.extraClip(), template.customArtwork()}).toList());
        });
    }

    /** Une cellule n'accueille qu'un PNJ : le dernier lu l'emporte. */
    @Override
    public void saveSpawns(Collection<NpcSpawn> newSpawns) {
        Map<MapPosition, NpcSpawn> byPosition = new HashMap<>();
        newSpawns.forEach(spawn -> byPosition.put(spawn.position(), spawn));
        Collection<NpcSpawn> spawns = byPosition.values();
        if (spawns.isEmpty()) {
            return;
        }
        transaction.executeWithoutResult(status -> {
            jdbc.batchUpdate("DELETE FROM npc_spawns WHERE map_id = ? AND cell_id = ?",
                    spawns.stream().map(spawn -> new Object[] {
                        spawn.position().mapId(), spawn.position().cellId()}).toList());
            jdbc.batchUpdate("INSERT INTO npc_spawns (map_id, cell_id, template_id, orientation) VALUES (?, ?, ?, ?)",
                    spawns.stream().map(spawn -> new Object[] {spawn.position().mapId(), spawn.position().cellId(),
                        spawn.templateId(), spawn.orientation().id()}).toList());
        });
    }
}
