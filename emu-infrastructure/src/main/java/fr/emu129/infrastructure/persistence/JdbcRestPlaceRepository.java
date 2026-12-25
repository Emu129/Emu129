package fr.emu129.infrastructure.persistence;

import java.util.Objects;

import org.springframework.jdbc.core.JdbcTemplate;

import fr.emu129.application.port.out.RestPlaceRepository;

/** Intérieurs des maisons, et cartes où se tient un tavernier. */
public final class JdbcRestPlaceRepository implements RestPlaceRepository {

    private final JdbcTemplate jdbc;

    public JdbcRestPlaceRepository(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public boolean isComfortable(int mapId) {
        Integer found = jdbc.queryForObject("""
                SELECT (SELECT COUNT(*) FROM house_doors WHERE inside_map_id = ?)
                     + (SELECT COUNT(*) FROM npc_placements
                        JOIN npc_templates ON npc_templates.id = npc_placements.template_id
                        WHERE npc_placements.map_id = ? AND npc_templates.name LIKE 'Tavernier %')""",
                Integer.class, mapId, mapId);
        return found != null && found > 0;
    }
}
