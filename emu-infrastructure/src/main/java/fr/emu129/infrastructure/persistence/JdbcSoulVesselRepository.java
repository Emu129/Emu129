package fr.emu129.infrastructure.persistence;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import org.springframework.jdbc.core.JdbcTemplate;

import fr.emu129.application.port.out.SoulVesselRepository;
import fr.emu129.domain.item.SoulVessel;

/** Fragments de Dofus et Bouclier des âmes de la base monde (tables soul_vessel*). */
public final class JdbcSoulVesselRepository implements SoulVesselRepository {

    private final JdbcTemplate jdbc;

    public JdbcSoulVesselRepository(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public Optional<SoulVessel> findSoulVessel(int templateId) {
        return jdbc.queryForList("SELECT capacity FROM soul_vessels WHERE item_template_id = ?", Integer.class,
                templateId).stream().findFirst().map(capacity -> new SoulVessel(templateId, capacity,
                Set.copyOf(numbers("SELECT dofus_template_id FROM soul_vessel_companions WHERE item_template_id = ?",
                        templateId)),
                Set.copyOf(numbers("SELECT monster_id FROM soul_vessel_monsters WHERE item_template_id = ?",
                        templateId)),
                numbers("""
                        SELECT objective_id FROM soul_vessel_objectives WHERE item_template_id = ?
                        ORDER BY position""", templateId)));
    }

    private List<Integer> numbers(String query, int templateId) {
        return jdbc.queryForList(query, Integer.class, templateId);
    }
}
