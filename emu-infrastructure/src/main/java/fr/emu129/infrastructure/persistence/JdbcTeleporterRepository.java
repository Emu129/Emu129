package fr.emu129.infrastructure.persistence;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import fr.emu129.application.port.out.TeleporterRepository;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.world.Teleporter;

/** Téléporteurs de la base monde. */
public final class JdbcTeleporterRepository implements TeleporterRepository {

    private final JdbcTemplate jdbc;
    private final TransactionTemplate transaction;

    public JdbcTeleporterRepository(JdbcTemplate jdbc, TransactionTemplate transaction) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
        this.transaction = Objects.requireNonNull(transaction, "transaction");
    }

    @Override
    public Optional<Teleporter> findAt(MapPosition location) {
        List<Teleporter> found = jdbc.query("""
                SELECT target_map_id, target_cell_id FROM map_teleporters WHERE map_id = ? AND cell_id = ?""",
                (row, rowNumber) -> new Teleporter(location,
                        new MapPosition(row.getInt("target_map_id"), row.getInt("target_cell_id"))),
                location.mapId(), location.cellId());
        return found.stream().findFirst();
    }

    @Override
    public List<Teleporter> findOnMap(int mapId) {
        return jdbc.query("""
                SELECT cell_id, target_map_id, target_cell_id FROM map_teleporters WHERE map_id = ?""",
                (row, rowNumber) -> new Teleporter(new MapPosition(mapId, row.getInt("cell_id")),
                        new MapPosition(row.getInt("target_map_id"), row.getInt("target_cell_id"))),
                mapId);
    }

    @Override
    public int count() {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM map_teleporters", Integer.class);
        return count == null ? 0 : count;
    }

    /** Une cellule n'a qu'un téléporteur : le dernier lu l'emporte, comme dans l'export d'origine. */
    @Override
    public void saveAll(Collection<Teleporter> newTeleporters) {
        Map<MapPosition, Teleporter> byLocation = new LinkedHashMap<>();
        newTeleporters.forEach(teleporter -> byLocation.put(teleporter.location(), teleporter));
        Collection<Teleporter> teleporters = byLocation.values();
        if (teleporters.isEmpty()) {
            return;
        }
        transaction.executeWithoutResult(status -> {
            jdbc.batchUpdate("DELETE FROM map_teleporters WHERE map_id = ? AND cell_id = ?",
                    teleporters.stream().map(teleporter -> new Object[] {
                        teleporter.location().mapId(), teleporter.location().cellId()}).toList());
            jdbc.batchUpdate("""
                    INSERT INTO map_teleporters (map_id, cell_id, target_map_id, target_cell_id)
                    VALUES (?, ?, ?, ?)""",
                    teleporters.stream().map(teleporter -> new Object[] {
                        teleporter.location().mapId(), teleporter.location().cellId(),
                        teleporter.destination().mapId(), teleporter.destination().cellId()}).toList());
        });
    }
}
