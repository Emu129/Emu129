package fr.emu129.infrastructure.persistence;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import fr.emu129.application.port.out.ExperienceRepository;
import fr.emu129.domain.character.ExperienceTable;

/** Table d'expérience de la base monde, gardée en mémoire après la première lecture. */
public final class JdbcExperienceRepository implements ExperienceRepository {

    private final JdbcTemplate jdbc;
    private final TransactionTemplate transaction;
    private volatile ExperienceTable cached;

    public JdbcExperienceRepository(JdbcTemplate jdbc, TransactionTemplate transaction) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
        this.transaction = Objects.requireNonNull(transaction, "transaction");
    }

    @Override
    public ExperienceTable load() {
        ExperienceTable table = cached;
        if (table == null) {
            Map<Integer, Long> floors = new HashMap<>();
            jdbc.query("SELECT level, character_experience FROM experience_levels",
                    row -> {
                        floors.put(row.getInt("level"), row.getLong("character_experience"));
                    });
            table = floors.isEmpty() ? ExperienceTable.empty() : ExperienceTable.of(floors);
            cached = table;
        }
        return table;
    }

    @Override
    public void save(ExperienceTable table) {
        List<Object[]> rows = table.floorsByLevel().entrySet().stream()
                .map(entry -> new Object[] {entry.getKey(), entry.getValue()})
                .toList();
        transaction.executeWithoutResult(status -> {
            jdbc.update("DELETE FROM experience_levels");
            jdbc.batchUpdate("INSERT INTO experience_levels (level, character_experience) VALUES (?, ?)", rows);
        });
        cached = table;
    }
}
