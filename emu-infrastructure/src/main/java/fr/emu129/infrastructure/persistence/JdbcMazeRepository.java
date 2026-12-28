package fr.emu129.infrastructure.persistence;

import java.util.List;
import java.util.Objects;

import org.springframework.jdbc.core.JdbcTemplate;

import fr.emu129.application.port.out.MazeRepository;
import fr.emu129.domain.world.MazeDoor;

/** Portes du labyrinthe du Dragon Cochon de la base monde (table maze_doors). */
public final class JdbcMazeRepository implements MazeRepository {

    private final JdbcTemplate jdbc;

    public JdbcMazeRepository(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public List<MazeDoor> findDoors() {
        return jdbc.query("""
                SELECT d.map_id, d.side, d.door_cell_id, d.exit_cell_id, e.target_map_id
                FROM maze_doors d JOIN map_exits e ON e.map_id = d.map_id AND e.cell_id = d.exit_cell_id
                ORDER BY d.map_id, d.door_cell_id""", (row, rowNumber) -> new MazeDoor(row.getInt("map_id"),
                MazeDoor.Side.valueOf(row.getString("side")), row.getInt("door_cell_id"),
                row.getInt("exit_cell_id"), row.getInt("target_map_id")));
    }
}
