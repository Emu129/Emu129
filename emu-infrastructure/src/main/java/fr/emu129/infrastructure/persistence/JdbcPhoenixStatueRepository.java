package fr.emu129.infrastructure.persistence;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;

import fr.emu129.application.port.out.PhoenixStatueRepository;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.world.PhoenixStatue;

/** Statues de phénix de la base monde (table phoenix_statues). */
public final class JdbcPhoenixStatueRepository implements PhoenixStatueRepository {

    private final JdbcTemplate jdbc;

    public JdbcPhoenixStatueRepository(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public List<PhoenixStatue> findAll() {
        return jdbc.query("SELECT map_id, cell_id, arrival_cell_id FROM phoenix_statues ORDER BY map_id",
                (row, rowNumber) -> {
                    int mapId = row.getInt("map_id");
                    int arrivalCell = row.getInt("arrival_cell_id");
                    Optional<MapPosition> arrival = row.wasNull() ? Optional.empty()
                            : Optional.of(new MapPosition(mapId, arrivalCell));
                    return new PhoenixStatue(new MapPosition(mapId, row.getInt("cell_id")), arrival);
                });
    }
}
