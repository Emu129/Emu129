package fr.emu129.infrastructure.persistence;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;

import fr.emu129.application.port.out.MountCatalog;
import fr.emu129.domain.character.ExperienceTable;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.mount.MountModel;
import fr.emu129.domain.mount.MountPark;

/**
 * Races de dragodindes, enclos publics et expérience des montures, lus une fois dans la base monde. Les bonus
 * d'une race sont les effets de son certificat.
 */
public final class JdbcMountCatalog implements MountCatalog {

    private final JdbcTemplate jdbc;
    private volatile Catalog cached;

    public JdbcMountCatalog(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public Optional<MountModel> findModel(int modelId) {
        return Optional.ofNullable(catalog().models().get(modelId));
    }

    @Override
    public Optional<MountModel> findModelByCertificate(int templateId) {
        return catalog().models().values().stream()
                .filter(model -> model.certificateTemplateId() == templateId)
                .findFirst();
    }

    @Override
    public Optional<MountPark> findPark(int mapId) {
        return Optional.ofNullable(catalog().parks().get(mapId));
    }

    @Override
    public ExperienceTable experience() {
        return catalog().experience();
    }

    private Catalog catalog() {
        Catalog catalog = cached;
        if (catalog == null) {
            catalog = load();
            cached = catalog;
        }
        return catalog;
    }

    private Catalog load() {
        Map<Integer, List<ItemEffect>> effects = new HashMap<>();
        jdbc.query("""
                        SELECT m.id, e.effect_id, e.min_value, e.max_value
                        FROM mount_models m JOIN item_template_effects e ON e.template_id = m.certificate_template_id
                        ORDER BY m.id, e.position""",
                row -> {
                    effects.computeIfAbsent(row.getInt("id"), id -> new ArrayList<>())
                            .add(new ItemEffect(row.getInt("effect_id"), row.getInt("min_value"),
                                    row.getInt("max_value")));
                });
        Map<Integer, MountModel> models = new HashMap<>();
        jdbc.query("SELECT id, name, certificate_template_id FROM mount_models", row -> {
            int id = row.getInt("id");
            models.put(id, new MountModel(id, row.getString("name"), row.getInt("certificate_template_id"),
                    effects.getOrDefault(id, List.of())));
        });
        Map<Integer, MountPark> parks = new HashMap<>();
        jdbc.query("SELECT map_id, cell_id, size FROM mount_parks", row -> {
            parks.put(row.getInt("map_id"),
                    new MountPark(row.getInt("map_id"), row.getInt("cell_id"), row.getInt("size")));
        });
        Map<Integer, Long> floors = new HashMap<>();
        jdbc.query("SELECT level, experience FROM mount_experience_levels", row -> {
            floors.put(row.getInt("level"), row.getLong("experience"));
        });
        return new Catalog(Map.copyOf(models), Map.copyOf(parks),
                floors.isEmpty() ? ExperienceTable.empty() : ExperienceTable.of(floors));
    }

    private record Catalog(Map<Integer, MountModel> models, Map<Integer, MountPark> parks,
                           ExperienceTable experience) {
    }
}
