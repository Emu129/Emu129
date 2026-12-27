package fr.emu129.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;

import fr.emu129.application.port.out.TeleporterRepository;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.world.Teleporter;

/** Sorties de carte de la base monde (tables map_exits et map_exit_items). */
public final class JdbcTeleporterRepository implements TeleporterRepository {

    private static final String TOLLS = """
            SELECT t.cell_id, t.item_template_id, i.name, t.quantity, t.consumed
            FROM map_exit_items t JOIN item_templates i ON i.id = t.item_template_id""";

    private final JdbcTemplate jdbc;

    public JdbcTeleporterRepository(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public Optional<Teleporter> findAt(MapPosition location) {
        // Lus d'abord : une requête dans une autre se bloquerait, la base monde n'a qu'une connexion.
        List<Teleporter.Toll> tolls = tollsOf(location);
        List<Teleporter> found = jdbc.query("""
                SELECT target_map_id, target_cell_id FROM map_exits WHERE map_id = ? AND cell_id = ?""",
                (row, rowNumber) -> new Teleporter(location,
                        new MapPosition(row.getInt("target_map_id"), row.getInt("target_cell_id")), tolls),
                location.mapId(), location.cellId());
        return found.stream().findFirst();
    }

    @Override
    public List<Teleporter> findOnMap(int mapId) {
        Map<Integer, List<Teleporter.Toll>> tolls = new HashMap<>();
        jdbc.query(TOLLS + " WHERE t.map_id = ? ORDER BY t.item_template_id", row -> {
            tolls.computeIfAbsent(row.getInt("cell_id"), cell -> new ArrayList<>()).add(tollFrom(row));
        }, mapId);
        return jdbc.query("""
                SELECT cell_id, target_map_id, target_cell_id FROM map_exits WHERE map_id = ?""",
                (row, rowNumber) -> new Teleporter(new MapPosition(mapId, row.getInt("cell_id")),
                        new MapPosition(row.getInt("target_map_id"), row.getInt("target_cell_id")),
                        tolls.getOrDefault(row.getInt("cell_id"), List.of())),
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
        removeTolls(teleporter.location());
        teleporter.tolls().forEach(toll -> jdbc.update("""
                INSERT INTO map_exit_items (map_id, cell_id, item_template_id, quantity, consumed)
                VALUES (?, ?, ?, ?, ?)""",
                teleporter.location().mapId(), teleporter.location().cellId(), toll.itemTemplateId(), toll.quantity(),
                toll.consumed() ? 1 : 0));
    }

    @Override
    public void remove(MapPosition location) {
        removeTolls(location);
        jdbc.update("DELETE FROM map_exits WHERE map_id = ? AND cell_id = ?", location.mapId(), location.cellId());
    }

    @Override
    public int count() {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM map_exits", Integer.class);
        return count == null ? 0 : count;
    }

    private List<Teleporter.Toll> tollsOf(MapPosition location) {
        return jdbc.query(TOLLS + " WHERE t.map_id = ? AND t.cell_id = ? ORDER BY t.item_template_id",
                (row, rowNumber) -> tollFrom(row), location.mapId(), location.cellId());
    }

    private void removeTolls(MapPosition location) {
        jdbc.update("DELETE FROM map_exit_items WHERE map_id = ? AND cell_id = ?", location.mapId(),
                location.cellId());
    }

    private static Teleporter.Toll tollFrom(ResultSet row) throws SQLException {
        return new Teleporter.Toll(row.getInt("item_template_id"), row.getString("name"), row.getInt("quantity"),
                row.getInt("consumed") == 1);
    }
}
