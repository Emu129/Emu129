package fr.emu129.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;

import fr.emu129.application.port.out.InteractiveObjectRepository;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.world.HouseDoor;
import fr.emu129.domain.world.Skill;

/** Objets interactifs de la base monde (tables interactive_object_graphics, skills, house_doors). */
public final class JdbcInteractiveObjectRepository implements InteractiveObjectRepository {

    private static final String HOUSE_DOOR_COLUMNS =
            "SELECT map_id, cell_id, house_id, inside_map_id, inside_cell_id FROM house_doors ";

    private final JdbcTemplate jdbc;

    public JdbcInteractiveObjectRepository(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public Optional<Integer> findTypeOfGraphic(int gfxId) {
        return jdbc.query("SELECT type_id FROM interactive_object_graphics WHERE gfx_id = ?",
                (row, rowNumber) -> row.getInt("type_id"), gfxId).stream().findFirst();
    }

    @Override
    public Optional<Skill> findSkill(int skillId) {
        return jdbc.query("SELECT id, type_id, job_id FROM skills WHERE id = ?",
                (row, rowNumber) -> new Skill(row.getInt("id"), row.getInt("type_id"), row.getInt("job_id")),
                skillId).stream().findFirst();
    }

    @Override
    public Optional<HouseDoor> findHouseDoor(MapPosition door) {
        return jdbc.query(HOUSE_DOOR_COLUMNS + "WHERE map_id = ? AND cell_id = ?",
                (row, rowNumber) -> houseDoor(row), door.mapId(), door.cellId()).stream().findFirst();
    }

    @Override
    public List<HouseDoor> findHouseDoorsOn(int mapId) {
        return jdbc.query(HOUSE_DOOR_COLUMNS + "WHERE map_id = ? ORDER BY cell_id",
                (row, rowNumber) -> houseDoor(row), mapId);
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
