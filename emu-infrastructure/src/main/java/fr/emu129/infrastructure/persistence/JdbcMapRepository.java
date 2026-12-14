package fr.emu129.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import fr.emu129.application.port.out.MapRepository;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;

/**
 * Cartes de la base monde. SQL standard : identique sur SQLite et PostgreSQL. Les cartes ne changent
 * pas en cours de partie : chacune est gardée en mémoire après sa première lecture.
 */
public final class JdbcMapRepository implements MapRepository {

    private final JdbcTemplate jdbc;
    private final TransactionTemplate transaction;
    private final ConcurrentMap<Integer, GameMap> cache = new ConcurrentHashMap<>();

    public JdbcMapRepository(JdbcTemplate jdbc, TransactionTemplate transaction) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
        this.transaction = Objects.requireNonNull(transaction, "transaction");
    }

    @Override
    public Optional<GameMap> findById(int mapId) {
        GameMap cached = cache.get(mapId);
        if (cached != null) {
            return Optional.of(cached);
        }
        List<GameMap> found = jdbc.query("""
                SELECT id, version, encryption_key, width, height, x, y, sub_area_id, cell_data
                FROM maps WHERE id = ?""", JdbcMapRepository::toMap, mapId);
        found.forEach(map -> cache.put(map.id(), map));
        return found.stream().findFirst();
    }

    @Override
    public int count() {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM maps", Integer.class);
        return count == null ? 0 : count;
    }

    @Override
    public List<GameMap> findByCoordinates(int x, int y) {
        return jdbc.query("""
                SELECT id, version, encryption_key, width, height, x, y, sub_area_id, cell_data
                FROM maps WHERE x = ? AND y = ? ORDER BY id""", JdbcMapRepository::toMap, x, y);
    }

    @Override
    public List<GameMap> findAll() {
        return jdbc.query("""
                SELECT id, version, encryption_key, width, height, x, y, sub_area_id, cell_data
                FROM maps ORDER BY id""", JdbcMapRepository::toMap);
    }

    @Override
    public void deleteAll(Collection<Integer> mapIds) {
        if (mapIds.isEmpty()) {
            return;
        }
        mapIds.forEach(cache::remove);
        transaction.executeWithoutResult(status -> jdbc.batchUpdate("DELETE FROM maps WHERE id = ?",
                mapIds.stream().map(id -> new Object[] {id}).toList()));
    }

    /** Un seul lot dans une transaction : indispensable pour que SQLite importe vite. */
    @Override
    public void saveAll(Collection<GameMap> maps) {
        if (maps.isEmpty()) {
            return;
        }
        List<Object[]> rows = maps.stream().map(map -> new Object[] {
            map.id(), map.version(), map.key(), map.width(), map.height(), map.coordinates().x(),
            map.coordinates().y(), map.coordinates().subAreaId(), map.cellData()}).toList();
        maps.forEach(map -> cache.remove(map.id()));
        transaction.executeWithoutResult(status -> {
            jdbc.batchUpdate("DELETE FROM maps WHERE id = ?",
                    maps.stream().map(map -> new Object[] {map.id()}).toList());
            jdbc.batchUpdate("""
                    INSERT INTO maps (id, version, encryption_key, width, height, x, y, sub_area_id, cell_data)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)""", rows);
        });
    }

    private static GameMap toMap(ResultSet row, int rowNumber) throws SQLException {
        return new GameMap(row.getInt("id"), row.getString("version"), row.getString("encryption_key"),
                row.getInt("width"), row.getInt("height"),
                new MapCoordinates(row.getInt("x"), row.getInt("y"), row.getInt("sub_area_id")),
                row.getString("cell_data"));
    }
}
