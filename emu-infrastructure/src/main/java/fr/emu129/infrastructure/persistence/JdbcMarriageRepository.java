package fr.emu129.infrastructure.persistence;

import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.MarriageRepository;
import fr.emu129.domain.character.CharacterId;

/** Mariages de la sauvegarde. SQL standard : identique sur SQLite et PostgreSQL. */
public final class JdbcMarriageRepository implements MarriageRepository {

    private final JdbcClient jdbc;

    public JdbcMarriageRepository(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public Optional<CharacterId> findSpouse(CharacterId id) {
        return jdbc.sql("""
                SELECT second_character_id AS spouse_id FROM marriages WHERE first_character_id = ?
                UNION ALL
                SELECT first_character_id AS spouse_id FROM marriages WHERE second_character_id = ?""")
                .params(id.value(), id.value())
                .query((row, rowNumber) -> new CharacterId(row.getLong("spouse_id")))
                .optional();
    }

    @Override
    public void marry(CharacterId first, CharacterId second) {
        jdbc.sql("INSERT INTO marriages (first_character_id, second_character_id) VALUES (?, ?)")
                .params(first.value(), second.value())
                .update();
    }

    @Override
    public void divorce(CharacterId id) {
        jdbc.sql("DELETE FROM marriages WHERE first_character_id = ? OR second_character_id = ?")
                .params(id.value(), id.value())
                .update();
    }
}
