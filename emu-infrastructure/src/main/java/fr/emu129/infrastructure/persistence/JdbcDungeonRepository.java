package fr.emu129.infrastructure.persistence;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

import org.springframework.jdbc.core.JdbcTemplate;

import fr.emu129.application.port.out.DungeonRepository;
import fr.emu129.domain.world.Dungeon;
import fr.emu129.domain.world.DungeonRoom;
import fr.emu129.domain.world.MapPosition;

/** Donjons de la base monde (tables dungeons, dungeon_rooms et dungeon_maps). */
public final class JdbcDungeonRepository implements DungeonRepository {

    private final JdbcTemplate jdbc;

    public JdbcDungeonRepository(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public List<Dungeon> findAll() {
        return jdbc.query("""
                SELECT id, name, key_item_id, entrance_map_id, first_room_map_id, first_room_cell_id
                FROM dungeons ORDER BY name, id""",
                (row, rowNumber) -> {
                    int keyItemId = row.getInt("key_item_id");
                    OptionalInt key = row.wasNull() ? OptionalInt.empty() : OptionalInt.of(keyItemId);
                    return new Dungeon(row.getInt("id"), row.getString("name"), key, row.getInt("entrance_map_id"),
                            new MapPosition(row.getInt("first_room_map_id"), row.getInt("first_room_cell_id")));
                });
    }

    @Override
    public Optional<DungeonRoom> findRoom(int mapId) {
        List<MapPosition> nextRooms = jdbc.query("""
                SELECT target_map_id, target_cell_id FROM dungeon_rooms WHERE map_id = ? ORDER BY position""",
                (row, rowNumber) -> new MapPosition(row.getInt("target_map_id"), row.getInt("target_cell_id")),
                mapId);
        return nextRooms.isEmpty() ? Optional.empty() : Optional.of(new DungeonRoom(mapId, nextRooms));
    }

    @Override
    public boolean isInDungeon(int mapId) {
        return !jdbc.queryForList("SELECT map_id FROM dungeon_maps WHERE map_id = ?", Integer.class, mapId).isEmpty();
    }
}
