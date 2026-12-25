package fr.emu129.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;

import fr.emu129.application.port.out.ZaapiRepository;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.world.Zaapi;

/** Zaapis de la base monde (table zaapis) ; une cité est une zone (table areas). */
public final class JdbcZaapiRepository implements ZaapiRepository {

    private final JdbcTemplate jdbc;

    public JdbcZaapiRepository(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public List<Zaapi> findInCityOf(int mapId) {
        return jdbc.query("""
                SELECT zaapis.map_id, zaapis.arrival_cell_id
                FROM zaapis
                JOIN maps ON maps.id = zaapis.map_id
                JOIN sub_areas ON sub_areas.id = maps.sub_area_id
                WHERE sub_areas.area_id = (
                    SELECT here.area_id FROM sub_areas here
                    JOIN maps current_map ON current_map.sub_area_id = here.id
                    WHERE current_map.id = ?)
                ORDER BY zaapis.map_id""", (row, rowNumber) -> toZaapi(row), mapId);
    }

    @Override
    public Optional<Zaapi> findOnMap(int mapId) {
        return jdbc.query("SELECT map_id, arrival_cell_id FROM zaapis WHERE map_id = ?",
                (row, rowNumber) -> toZaapi(row), mapId).stream().findFirst();
    }

    private static Zaapi toZaapi(ResultSet row) throws SQLException {
        return new Zaapi(new MapPosition(row.getInt("map_id"), row.getInt("arrival_cell_id")));
    }
}
