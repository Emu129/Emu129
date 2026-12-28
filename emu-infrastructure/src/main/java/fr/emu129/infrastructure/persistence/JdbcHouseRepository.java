package fr.emu129.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;

import fr.emu129.application.port.out.HouseRepository;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.house.House;
import fr.emu129.domain.world.HouseDoor;

/** Maisons de la base monde (tables houses, house_maps, house_doors). */
public final class JdbcHouseRepository implements HouseRepository {

    private static final String DOOR_COLUMNS =
            "SELECT map_id, cell_id, house_id, inside_map_id, inside_cell_id FROM house_doors ";

    private final JdbcTemplate jdbc;

    public JdbcHouseRepository(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public Optional<House> find(int houseId) {
        return jdbc.query("SELECT id, price FROM houses WHERE id = ?", (row, rowNumber) -> house(row), houseId)
                .stream().findFirst();
    }

    @Override
    public Optional<House> findByRoom(int mapId) {
        return jdbc.query("SELECT h.id, h.price FROM house_maps m JOIN houses h ON h.id = m.house_id "
                + "WHERE m.map_id = ?", (row, rowNumber) -> house(row), mapId).stream().findFirst();
    }

    @Override
    public List<Integer> findRooms(int houseId) {
        return jdbc.queryForList("SELECT map_id FROM house_maps WHERE house_id = ? ORDER BY map_id", Integer.class,
                houseId);
    }

    @Override
    public List<HouseDoor> findDoors(int houseId) {
        return jdbc.query(DOOR_COLUMNS + "WHERE house_id = ? ORDER BY map_id, cell_id",
                (row, rowNumber) -> houseDoor(row), houseId);
    }

    @Override
    public List<HouseDoor> findDoorsOn(int mapId) {
        return jdbc.query(DOOR_COLUMNS + "WHERE map_id = ? ORDER BY cell_id",
                (row, rowNumber) -> houseDoor(row), mapId);
    }

    private static House house(ResultSet row) throws SQLException {
        return new House(row.getInt("id"), row.getLong("price"));
    }

    private static HouseDoor houseDoor(ResultSet row) throws SQLException {
        int insideMapId = row.getInt("inside_map_id");
        Optional<MapPosition> inside = row.wasNull()
                ? Optional.empty()
                : Optional.of(new MapPosition(insideMapId, row.getInt("inside_cell_id")));
        return new HouseDoor(new MapPosition(row.getInt("map_id"), row.getInt("cell_id")), row.getInt("house_id"),
                inside);
    }
}
