package fr.emu129.infrastructure.persistence;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.jdbc.core.JdbcTemplate;

import fr.emu129.application.port.out.IncarnationRepository;
import fr.emu129.domain.character.ExperienceTable;
import fr.emu129.domain.item.Incarnation;

public final class JdbcIncarnationRepository implements IncarnationRepository {

    private final JdbcTemplate jdbc;

    public JdbcIncarnationRepository(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public List<Incarnation> findAll() {
        Map<Integer, List<Integer>> spells = new HashMap<>();
        jdbc.query("SELECT item_template_id, spell_id FROM incarnation_spells ORDER BY item_template_id, position",
                row -> {
                    spells.computeIfAbsent(row.getInt("item_template_id"), weapon -> new ArrayList<>())
                            .add(row.getInt("spell_id"));
                });
        Map<String, Map<Integer, Long>> experience = new HashMap<>();
        jdbc.query("SELECT family, level, experience FROM incarnation_experience_levels", row -> {
            experience.computeIfAbsent(row.getString("family"), family -> new HashMap<>())
                    .put(row.getInt("level"), row.getLong("experience"));
        });
        return jdbc.query("SELECT item_template_id, gfx_id, family FROM incarnations ORDER BY item_template_id",
                (row, rowNumber) -> new Incarnation(row.getInt("item_template_id"), row.getInt("gfx_id"),
                        spells.getOrDefault(row.getInt("item_template_id"), List.of()),
                        ExperienceTable.of(experience.getOrDefault(row.getString("family"), Map.of()))));
    }
}
