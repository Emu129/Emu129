package fr.emu129.infrastructure.persistence;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import org.springframework.jdbc.core.JdbcTemplate;

import fr.emu129.application.port.out.ExperienceRepository;
import fr.emu129.domain.character.ExperienceTable;

/** Table d'expérience de la base monde, gardée en mémoire après la première lecture. */
public final class JdbcExperienceRepository implements ExperienceRepository {

    private final JdbcTemplate jdbc;
    private volatile ExperienceTable cached;

    public JdbcExperienceRepository(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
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
}
