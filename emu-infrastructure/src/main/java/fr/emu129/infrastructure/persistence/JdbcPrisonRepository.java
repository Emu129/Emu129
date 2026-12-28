package fr.emu129.infrastructure.persistence;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.jdbc.core.JdbcTemplate;

import fr.emu129.application.port.out.PrisonRepository;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.prison.PenalCode;
import fr.emu129.domain.prison.Prison;
import fr.emu129.domain.prison.Sentence;

public final class JdbcPrisonRepository implements PrisonRepository {

    private final JdbcTemplate jdbc;

    public JdbcPrisonRepository(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public PenalCode load() {
        List<Prison> prisons = jdbc.query("SELECT * FROM prisons ORDER BY city",
                (row, rowNumber) -> new Prison(Alignment.valueOf(row.getString("city")),
                        new MapPosition(row.getInt("map_id"), row.getInt("cell_id")), row.getInt("guard_npc_id"),
                        row.getInt("hopeless_question_id")));
        Map<Integer, Sentence> sentences = new HashMap<>();
        jdbc.query("SELECT * FROM prison_sentences", row -> {
            sentences.put(row.getInt("grade"),
                    new Sentence(Duration.ofMinutes(row.getInt("minutes")), row.getInt("question_id")));
        });
        return new PenalCode(prisons, sentences);
    }
}
