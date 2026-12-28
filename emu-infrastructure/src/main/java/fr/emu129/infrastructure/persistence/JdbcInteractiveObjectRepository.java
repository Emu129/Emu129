package fr.emu129.infrastructure.persistence;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;

import fr.emu129.application.port.out.InteractiveObjectRepository;
import fr.emu129.domain.world.Skill;

/** Objets interactifs de la base monde (tables interactive_object_graphics et skills). */
public final class JdbcInteractiveObjectRepository implements InteractiveObjectRepository {

    private final JdbcTemplate jdbc;

    public JdbcInteractiveObjectRepository(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public Optional<Integer> findTypeOfGraphic(int gfxId) {
        return jdbc.query("SELECT type_id FROM interactive_object_graphics WHERE gfx_id = ?",
                (row, rowNumber) -> row.getInt("type_id"), gfxId).stream().findFirst();
    }

    @Override
    public Optional<Skill> findSkill(int skillId) {
        return jdbc.query("SELECT id, type_id, job_id FROM skills WHERE id = ?",
                (row, rowNumber) -> new Skill(row.getInt("id"), row.getInt("type_id"), row.getInt("job_id")),
                skillId).stream().findFirst();
    }

    @Override
    public List<Skill> findSkillsOn(int objectTypeId) {
        return jdbc.query("SELECT id, type_id, job_id FROM skills WHERE type_id = ? ORDER BY id",
                (row, rowNumber) -> new Skill(row.getInt("id"), row.getInt("type_id"), row.getInt("job_id")),
                objectTypeId);
    }
}
