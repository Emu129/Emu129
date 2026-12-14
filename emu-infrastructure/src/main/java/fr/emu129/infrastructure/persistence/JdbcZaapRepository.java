package fr.emu129.infrastructure.persistence;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;

import fr.emu129.application.port.out.ZaapRepository;
import fr.emu129.domain.character.MapPosition;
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
                (row, rowNumber) -> new Zaap(new MapPosition(row.getInt("map_id"), row.getInt("arrival_cell_id"))));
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
}
