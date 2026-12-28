package fr.emu129.infrastructure.persistence;

import java.util.Objects;
import java.util.OptionalLong;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.JackpotRepository;

/** Cagnottes, dans la sauvegarde. SQL standard : identique sur SQLite et PostgreSQL. */
public final class JdbcJackpotRepository implements JackpotRepository {

    private final JdbcClient jdbc;

    public JdbcJackpotRepository(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public OptionalLong find(int answerId) {
        return jdbc.sql("SELECT kamas FROM jackpots WHERE answer_id = ?").param(answerId)
                .query((row, rowNumber) -> row.getLong("kamas")).list().stream()
                .mapToLong(Long::longValue)
                .findFirst();
    }

    @Override
    public void save(int answerId, long kamas) {
        jdbc.sql("""
                        INSERT INTO jackpots (answer_id, kamas) VALUES (?, ?)
                        ON CONFLICT (answer_id) DO UPDATE SET kamas = excluded.kamas""")
                .param(answerId).param(kamas)
                .update();
    }
}
