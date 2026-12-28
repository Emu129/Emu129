package fr.emu129.infrastructure.persistence;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.HuntRepository;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.hunt.Hunt;

/** Contrats de traque, dans la sauvegarde. SQL identique sur SQLite et PostgreSQL. */
public final class JdbcHuntRepository implements HuntRepository {

    private final JdbcClient jdbc;

    public JdbcHuntRepository(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public List<Hunt> findByHunter(CharacterId hunterId) {
        return jdbc.sql("SELECT * FROM hunts WHERE hunter_id = ? ORDER BY started_at DESC, target_id")
                .param(hunterId.value())
                .query((row, rowNumber) -> new Hunt(hunterId, new CharacterId(row.getLong("target_id")),
                        Instant.ofEpochMilli(row.getLong("started_at")),
                        Hunt.Outcome.valueOf(row.getString("outcome"))))
                .list();
    }

    @Override
    public void save(Hunt hunt) {
        jdbc.sql("""
                        INSERT INTO hunts (hunter_id, target_id, started_at, outcome) VALUES (?, ?, ?, ?)
                        ON CONFLICT (hunter_id, target_id)
                        DO UPDATE SET started_at = excluded.started_at, outcome = excluded.outcome""")
                .params(hunt.hunterId().value(), hunt.targetId().value(), hunt.startedAt().toEpochMilli(),
                        hunt.outcome().name())
                .update();
    }

    @Override
    public void forget(CharacterId hunterId) {
        jdbc.sql("DELETE FROM hunts WHERE hunter_id = ?").param(hunterId.value()).update();
    }
}
