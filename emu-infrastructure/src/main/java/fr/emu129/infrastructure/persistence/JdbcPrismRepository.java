package fr.emu129.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.PrismRepository;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.conquest.Prism;
import fr.emu129.domain.conquest.PrismId;

/** Prismes, dans la sauvegarde. SQL identique sur SQLite et PostgreSQL. */
public final class JdbcPrismRepository implements PrismRepository {

    private final JdbcClient jdbc;

    public JdbcPrismRepository(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public List<Prism> findAll() {
        return jdbc.sql("SELECT * FROM prisms ORDER BY id").query((row, rowNumber) -> toPrism(row)).list();
    }

    private static Prism toPrism(ResultSet row) throws SQLException {
        return new Prism(new PrismId(row.getLong("id")), row.getInt("sub_area_id"),
                Alignment.fromId(row.getInt("alignment")).orElseThrow(),
                new MapPosition(row.getInt("map_id"), row.getInt("cell_id")), row.getInt("honour"),
                Instant.ofEpochMilli(row.getLong("placed_at")));
    }

    @Override
    public Prism add(int subAreaId, Alignment alignment, MapPosition position, Instant placedAt) {
        jdbc.sql("""
                        INSERT INTO prisms (sub_area_id, alignment, map_id, cell_id, honour, placed_at)
                        VALUES (?, ?, ?, ?, 0, ?)""")
                .params(subAreaId, alignment.id(), position.mapId(), position.cellId(), placedAt.toEpochMilli())
                .update();
        return jdbc.sql("SELECT * FROM prisms WHERE sub_area_id = ?").param(subAreaId)
                .query((row, rowNumber) -> toPrism(row)).single();
    }

    @Override
    public void update(Prism prism) {
        jdbc.sql("UPDATE prisms SET alignment = ?, honour = ?, placed_at = ? WHERE id = ?")
                .params(prism.alignment().id(), prism.honour(), prism.placedAt().toEpochMilli(), prism.id().value())
                .update();
    }

    @Override
    public void remove(PrismId id) {
        jdbc.sql("DELETE FROM prisms WHERE id = ?").param(id.value()).update();
    }
}
