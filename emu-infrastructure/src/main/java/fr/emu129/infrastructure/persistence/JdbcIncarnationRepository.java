package fr.emu129.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;

import fr.emu129.application.port.out.IncarnationRepository;
import fr.emu129.domain.character.ExperienceTable;
import fr.emu129.domain.item.Incarnation;
import fr.emu129.domain.monster.SummonedMonster;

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
        return jdbc.query("""
                SELECT i.item_template_id, i.gfx_id, i.family, b.monster_id, b.grade FROM incarnations i
                LEFT JOIN incarnation_bodies b ON b.item_template_id = i.item_template_id
                ORDER BY i.item_template_id""",
                (row, rowNumber) -> new Incarnation(row.getInt("item_template_id"), row.getInt("gfx_id"),
                        spells.getOrDefault(row.getInt("item_template_id"), List.of()), body(row),
                        ExperienceTable.of(experience.getOrDefault(row.getString("family"), Map.of()))));
    }

    private static Optional<SummonedMonster> body(ResultSet row) throws SQLException {
        int monsterId = row.getInt("monster_id");
        return row.wasNull() ? Optional.empty() : Optional.of(new SummonedMonster(monsterId, row.getInt("grade")));
    }
}
