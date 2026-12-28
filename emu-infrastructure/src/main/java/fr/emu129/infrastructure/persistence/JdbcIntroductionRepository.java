package fr.emu129.infrastructure.persistence;

import java.util.Objects;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.IntroductionRepository;
import fr.emu129.domain.character.CharacterId;

/** Introductions déjà vues, dans la sauvegarde. SQL standard : identique sur SQLite et PostgreSQL. */
public final class JdbcIntroductionRepository implements IntroductionRepository {

    private final JdbcClient jdbc;

    public JdbcIntroductionRepository(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public boolean markShown(CharacterId id) {
        return jdbc.sql("INSERT INTO character_introductions (character_id) VALUES (?) ON CONFLICT DO NOTHING")
                .param(id.value())
                .update() > 0;
    }
}
