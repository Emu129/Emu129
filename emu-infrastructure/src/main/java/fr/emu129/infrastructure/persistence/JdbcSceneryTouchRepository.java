package fr.emu129.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

import org.springframework.jdbc.core.JdbcTemplate;

import fr.emu129.application.port.out.SceneryTouchRepository;
import fr.emu129.domain.monster.SummonedMonster;
import fr.emu129.domain.scene.SceneryTouch;
import fr.emu129.domain.scene.Teleporter;
import fr.emu129.domain.world.MapPosition;

/** Objets à toucher de la base monde (tables touchable_objects, emote_plinths et relic_candles). */
public final class JdbcSceneryTouchRepository implements SceneryTouchRepository {

    private final JdbcTemplate jdbc;

    public JdbcSceneryTouchRepository(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public Optional<SceneryTouch> findAt(MapPosition position) {
        return jdbc.query("""
                SELECT o.*, t.name AS toll_name FROM touchable_objects o
                LEFT JOIN item_templates t ON t.id = o.toll_item_id
                WHERE o.map_id = ? AND o.cell_id = ?""",
                (row, rowNumber) -> toTouch(row, position), position.mapId(), position.cellId()).stream().findFirst()
                .or(() -> plinthAt(position))
                .or(() -> candleAt(position))
                .or(() -> shrineAt(position));
    }

    private Optional<SceneryTouch> shrineAt(MapPosition position) {
        List<Integer> gifts = jdbc.query("""
                SELECT item_template_id FROM shrine_gifts
                WHERE map_id = ? AND cell_id = ? ORDER BY item_template_id""",
                (row, rowNumber) -> row.getInt("item_template_id"), position.mapId(), position.cellId());
        return jdbc.query("SELECT objective_id FROM shrines WHERE map_id = ? AND cell_id = ?",
                (row, rowNumber) -> (SceneryTouch) new SceneryTouch.Shrine(optional(row, "objective_id"), gifts),
                position.mapId(), position.cellId()).stream().findFirst();
    }

    private Optional<SceneryTouch> candleAt(MapPosition position) {
        return jdbc.query("""
                SELECT item_template_id, target_map_id, target_cell_id FROM relic_candles
                WHERE map_id = ? AND cell_id = ?""",
                (row, rowNumber) -> (SceneryTouch) new SceneryTouch.RelicCandle(row.getInt("item_template_id"),
                        new MapPosition(row.getInt("target_map_id"), row.getInt("target_cell_id"))),
                position.mapId(), position.cellId()).stream().findFirst();
    }

    private Optional<SceneryTouch> plinthAt(MapPosition position) {
        return jdbc.query("SELECT emote_id FROM emote_plinths WHERE map_id = ? AND cell_id = ?",
                (row, rowNumber) -> (SceneryTouch) new SceneryTouch.TeachEmote(row.getInt("emote_id")),
                position.mapId(), position.cellId()).stream().findFirst();
    }

    private static SceneryTouch toTouch(ResultSet row, MapPosition position) throws SQLException {
        return switch (row.getString("effect")) {
            case "TELEPORT" -> new SceneryTouch.Travel(new Teleporter(position,
                    new MapPosition(row.getInt("target_map_id"), row.getInt("target_cell_id")), tolls(row)),
                    optional(row, "cinematic_id"));
            case "SAVED_POSITION" -> new SceneryTouch.ReturnToSavedPosition();
            case "FIGHT" -> new SceneryTouch.Fight(
                    new SummonedMonster(row.getInt("monster_id"), row.getInt("monster_grade")));
            default -> throw new IllegalStateException("Unknown scenery effect " + row.getString("effect"));
        };
    }

    private static List<Teleporter.Toll> tolls(ResultSet row) throws SQLException {
        String name = row.getString("toll_name");
        return name == null ? List.of() : List.of(new Teleporter.Toll(row.getInt("toll_item_id"), name, 1, true));
    }

    private static OptionalInt optional(ResultSet row, String column) throws SQLException {
        int value = row.getInt(column);
        return row.wasNull() ? OptionalInt.empty() : OptionalInt.of(value);
    }
}
