package fr.emu129.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.PrisonerRepository;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.prison.Prisoner;

/** Prisonniers, dans la sauvegarde. SQL standard : identique sur SQLite et PostgreSQL. */
public final class JdbcPrisonerRepository implements PrisonerRepository {

    private final JdbcClient jdbc;

    public JdbcPrisonerRepository(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public Optional<Prisoner> find(CharacterId id) {
        return jdbc.sql("SELECT * FROM prisoners WHERE character_id = ?").param(id.value())
                .query((row, rowNumber) -> prisoner(row)).optional();
    }

    @Override
    public List<Prisoner> findHeldBy(Alignment city) {
        return jdbc.sql("SELECT * FROM prisoners WHERE city = ? ORDER BY character_id").param(city.name())
                .query((row, rowNumber) -> prisoner(row)).list();
    }

    @Override
    public void save(Prisoner prisoner) {
        jdbc.sql("""
                        INSERT INTO prisoners (character_id, city, grade, since) VALUES (?, ?, ?, ?)
                        ON CONFLICT (character_id)
                        DO UPDATE SET city = excluded.city, grade = excluded.grade, since = excluded.since""")
                .params(prisoner.id().value(), prisoner.city().name(), prisoner.grade(),
                        prisoner.since().toEpochMilli())
                .update();
    }

    @Override
    public void release(CharacterId id) {
        jdbc.sql("DELETE FROM prisoners WHERE character_id = ?").param(id.value()).update();
    }

    private static Prisoner prisoner(ResultSet row) throws SQLException {
        return new Prisoner(new CharacterId(row.getLong("character_id")), Alignment.valueOf(row.getString("city")),
                row.getInt("grade"), Instant.ofEpochMilli(row.getLong("since")));
    }
}
