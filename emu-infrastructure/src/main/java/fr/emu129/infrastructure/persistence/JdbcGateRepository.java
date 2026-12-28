package fr.emu129.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.TreeMap;

import org.springframework.jdbc.core.JdbcTemplate;

import fr.emu129.application.port.out.GateRepository;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.world.Gate;

/** Portes à leviers et à dalles de la base monde (tables gates, gate_cells, gate_levers et gate_conditions). */
public final class JdbcGateRepository implements GateRepository {

    private final JdbcTemplate jdbc;

    public JdbcGateRepository(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public List<Gate> findAll() {
        Map<Integer, Set<MapPosition>> doors = cells("SELECT * FROM gate_cells WHERE kind = 'DOOR'");
        Map<Integer, Set<MapPosition>> passages = cells("SELECT * FROM gate_cells WHERE kind = 'PASSAGE'");
        Map<Integer, Set<MapPosition>> levers = cells("SELECT * FROM gate_levers");
        Map<Integer, Map<Integer, Gate.Condition>> conditions = conditions();
        return jdbc.query("SELECT id, open_seconds, maze FROM gates ORDER BY id", (row, rowNumber) -> {
            int id = row.getInt("id");
            return new Gate(id, doors.getOrDefault(id, Set.of()), passages.getOrDefault(id, Set.of()),
                    levers.getOrDefault(id, Set.of()),
                    new ArrayList<>(conditions.getOrDefault(id, Map.of()).values()),
                    Duration.ofSeconds(row.getInt("open_seconds")), Optional.ofNullable(row.getString("maze")));
        });
    }

    private Map<Integer, Set<MapPosition>> cells(String query) {
        Map<Integer, Set<MapPosition>> cells = new HashMap<>();
        jdbc.query(query, row -> {
            cells.computeIfAbsent(row.getInt("gate_id"), id -> new HashSet<>()).add(cellOf(row));
        });
        return cells;
    }

    /** Par porte, puis par position : les cellules d'une même position sont au choix. */
    private Map<Integer, Map<Integer, Gate.Condition>> conditions() {
        Map<Integer, Map<Integer, Gate.Condition>> conditions = new HashMap<>();
        jdbc.query("SELECT * FROM gate_conditions", row -> {
            int item = row.getInt("item_template_id");
            OptionalInt itemTemplateId = row.wasNull() ? OptionalInt.empty() : OptionalInt.of(item);
            Gate.Condition condition = new Gate.Condition(Gate.Occupant.valueOf(row.getString("kind")),
                    Set.of(cellOf(row)), itemTemplateId);
            conditions.computeIfAbsent(row.getInt("gate_id"), id -> new TreeMap<>())
                    .merge(row.getInt("position"), condition, JdbcGateRepository::either);
        });
        return conditions;
    }

    private static Gate.Condition either(Gate.Condition first, Gate.Condition second) {
        Set<MapPosition> cells = new HashSet<>(first.cells());
        cells.addAll(second.cells());
        return new Gate.Condition(first.occupant(), cells, first.itemTemplateId());
    }

    private static MapPosition cellOf(ResultSet row) throws SQLException {
        return new MapPosition(row.getInt("map_id"), row.getInt("cell_id"));
    }
}
