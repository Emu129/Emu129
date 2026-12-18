package fr.emu129.infrastructure.persistence;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;

import fr.emu129.application.port.out.TeleporterRepository;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.world.Teleporter;

/** Sorties de carte de la base monde (table map_exits). */
public final class JdbcTeleporterRepository implements TeleporterRepository {

    private final JdbcTemplate jdbc;

    public JdbcTeleporterRepository(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public Optional<Teleporter> findAt(MapPosition location) {
        List<Teleporter> found = jdbc.query("""
                SELECT target_map_id, target_cell_id FROM map_exits WHERE map_id = ? AND cell_id = ?""",
                (row, rowNumber) -> new Teleporter(location,
                        new MapPosition(row.getInt("target_map_id"), row.getInt("target_cell_id"))),
                location.mapId(), location.cellId());
        return found.stream().findFirst();
    }

    @Override
    public List<Teleporter> findOnMap(int mapId) {
        return jdbc.query("""
                SELECT cell_id, target_map_id, target_cell_id FROM map_exits WHERE map_id = ?""",
                (row, rowNumber) -> new Teleporter(new MapPosition(mapId, row.getInt("cell_id")),
                        new MapPosition(row.getInt("target_map_id"), row.getInt("target_cell_id"))),
                mapId);
    }

    @Override
    public void save(Teleporter teleporter) {
        jdbc.update("""
                INSERT INTO map_exits (map_id, cell_id, target_map_id, target_cell_id) VALUES (?, ?, ?, ?)
                ON CONFLICT (map_id, cell_id) DO UPDATE
                SET target_map_id = excluded.target_map_id, target_cell_id = excluded.target_cell_id""",
                teleporter.location().mapId(), teleporter.location().cellId(), teleporter.destination().mapId(),
                teleporter.destination().cellId());
    }

    @Override
    public void remove(MapPosition location) {
        jdbc.update("DELETE FROM map_exits WHERE map_id = ? AND cell_id = ?", location.mapId(), location.cellId());
    }

    @Override
    public int count() {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM map_exits", Integer.class);
        return count == null ? 0 : count;
    }
}
