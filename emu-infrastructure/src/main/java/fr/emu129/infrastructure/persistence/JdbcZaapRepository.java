package fr.emu129.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;

import fr.emu129.application.port.out.ZaapRepository;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Zaap;

/** Zaaps de la base monde (table waypoints). */
public final class JdbcZaapRepository implements ZaapRepository {

    private final JdbcTemplate jdbc;

    public JdbcZaapRepository(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public List<Zaap> findAll() {
        return jdbc.query("SELECT map_id, arrival_cell_id FROM waypoints ORDER BY map_id",
                (row, rowNumber) -> toZaap(row));
    }

    @Override
    public List<Zaap> findOneWayFrom(int mapId) {
        return jdbc.query("""
                SELECT waypoints.map_id, waypoints.arrival_cell_id
                FROM waypoint_links JOIN waypoints ON waypoints.map_id = waypoint_links.target_map_id
                WHERE waypoint_links.map_id = ?
                ORDER BY waypoints.map_id""", (row, rowNumber) -> toZaap(row), mapId);
    }

    @Override
    public Optional<Zaap> findOnMap(int mapId) {
        return jdbc.query("SELECT arrival_cell_id FROM waypoints WHERE map_id = ?",
                (row, rowNumber) -> new Zaap(new MapPosition(mapId, row.getInt("arrival_cell_id"))), mapId)
                .stream().findFirst();
    }

    @Override
    public int count() {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM waypoints", Integer.class);
        return count == null ? 0 : count;
    }

    private static Zaap toZaap(ResultSet row) throws SQLException {
        return new Zaap(new MapPosition(row.getInt("map_id"), row.getInt("arrival_cell_id")));
    }
}
