package fr.emu129.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.stream.Collectors;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import fr.emu129.application.port.out.MapRepository;
import fr.emu129.domain.fight.FightPlaces;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCapabilities;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPlace;

/**
 * Cartes de la base monde. SQL standard : identique sur SQLite et PostgreSQL. Les cartes ne changent
 * pas en cours de partie : chacune est gardée en mémoire après sa première lecture.
 */
public final class JdbcMapRepository implements MapRepository {

    private static final String MAP_COLUMNS = "m.id, m.version, m.cipher_key, m.width, m.height, m.x, m.y, "
            + "m.sub_area_id, m.cells";
    private static final String PLACE_QUERY = "SELECT " + MAP_COLUMNS + """
            , s.name AS sub_area, a.name AS area, su.name AS super_area
            FROM maps m
            JOIN sub_areas s ON s.id = m.sub_area_id
            JOIN areas a ON a.id = s.area_id
            JOIN super_areas su ON su.id = a.super_area_id
            """;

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
        List<GameMap> found = jdbc.query("SELECT " + MAP_COLUMNS + " FROM maps m WHERE m.id = ?",
                JdbcMapRepository::toMap, mapId);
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
        return jdbc.query("SELECT " + MAP_COLUMNS + " FROM maps m WHERE m.x = ? AND m.y = ? ORDER BY m.id",
                JdbcMapRepository::toMap, x, y);
    }

    @Override
    public List<GameMap> findAll() {
        return jdbc.query("SELECT " + MAP_COLUMNS + " FROM maps m ORDER BY m.id", JdbcMapRepository::toMap);
    }

    @Override
    public Optional<MapPlace> findPlace(int mapId) {
        return jdbc.query(PLACE_QUERY + "WHERE m.id = ?", JdbcMapRepository::toPlace, mapId).stream().findFirst();
    }

    @Override
    public OptionalInt findAreaId(int mapId) {
        return jdbc.queryForList("SELECT s.area_id FROM maps m JOIN sub_areas s ON s.id = m.sub_area_id WHERE m.id = ?",
                Integer.class, mapId).stream().mapToInt(Integer::intValue).findFirst();
    }

    @Override
    public List<MapPlace> findPlacesAt(int x, int y) {
        return jdbc.query(PLACE_QUERY + "WHERE m.x = ? AND m.y = ? ORDER BY m.id", JdbcMapRepository::toPlace, x, y);
    }

    @Override
    public Optional<FightPlaces> findFightPlaces(int mapId) {
        return jdbc.query("SELECT first_team, second_team FROM map_fight_places WHERE map_id = ?",
                (row, rowNumber) -> new FightPlaces(cells(row.getString("first_team")),
                        cells(row.getString("second_team"))), mapId).stream().findFirst();
    }

    @Override
    public void saveFightPlaces(int mapId, FightPlaces places) {
        if (places.challengers().isEmpty() && places.defenders().isEmpty()) {
            jdbc.update("DELETE FROM map_fight_places WHERE map_id = ?", mapId);
            return;
        }
        jdbc.update("""
                INSERT INTO map_fight_places (map_id, first_team, second_team) VALUES (?, ?, ?)
                ON CONFLICT (map_id) DO UPDATE
                SET first_team = excluded.first_team, second_team = excluded.second_team""",
                mapId, join(places.challengers()), join(places.defenders()));
    }

    @Override
    public MapCapabilities findCapabilities(int mapId) {
        return jdbc.queryForList("SELECT capabilities FROM map_capabilities WHERE map_id = ?", Integer.class, mapId)
                .stream().findFirst().map(MapCapabilities::new).orElse(MapCapabilities.NONE);
    }

    private static String join(List<Integer> cells) {
        return cells.stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    /** « 12,34,56 » devient la liste des cellules. */
    private static List<Integer> cells(String list) {
        return Arrays.stream(list.split(",")).map(String::strip).filter(cell -> !cell.isEmpty())
                .map(Integer::valueOf).toList();
    }

    /** Un seul lot dans une transaction : indispensable pour que SQLite aille vite. */
    @Override
    public void updateAll(Collection<GameMap> maps) {
        if (maps.isEmpty()) {
            return;
        }
        maps.forEach(map -> cache.remove(map.id()));
        transaction.executeWithoutResult(status -> jdbc.batchUpdate(
                "UPDATE maps SET version = ?, cipher_key = ?, cells = ? WHERE id = ?",
                maps.stream().map(map -> new Object[] {
                    map.version(), map.key().isEmpty() ? null : map.key(), map.cellData(), map.id()}).toList()));
    }

    private static GameMap toMap(ResultSet row, int rowNumber) throws SQLException {
        String key = row.getString("cipher_key");
        return new GameMap(row.getInt("id"), row.getString("version"), key == null ? "" : key,
                row.getInt("width"), row.getInt("height"),
                new MapCoordinates(row.getInt("x"), row.getInt("y"), row.getInt("sub_area_id")),
                row.getString("cells"));
    }

    private static MapPlace toPlace(ResultSet row, int rowNumber) throws SQLException {
        return new MapPlace(toMap(row, rowNumber), row.getString("sub_area"), row.getString("area"),
                row.getString("super_area"));
    }
}
