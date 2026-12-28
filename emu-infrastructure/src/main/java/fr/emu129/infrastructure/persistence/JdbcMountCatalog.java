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
import fr.emu129.domain.mount.BreedingItem;
import fr.emu129.domain.mount.BreedingItemKind;
import fr.emu129.domain.mount.MountCrossings;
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
    public Optional<BreedingItem> findBreedingItem(int templateId) {
        return Optional.ofNullable(catalog().breedingItems().get(templateId));
    }

    @Override
    public MountCrossings crossings() {
        return catalog().crossings();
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
        jdbc.query("""
                        SELECT id, name, certificate_template_id, generation, max_maturity
                        FROM mount_models""", row -> {
            int id = row.getInt("id");
            models.put(id, new MountModel(id, row.getString("name"), row.getInt("certificate_template_id"),
                    effects.getOrDefault(id, List.of()), row.getInt("generation"), row.getInt("max_maturity")));
        });
        Map<Integer, BreedingItem> breedingItems = new HashMap<>();
        jdbc.query("SELECT template_id, kind, durability, gain FROM breeding_items", row -> {
            int templateId = row.getInt("template_id");
            BreedingItemKind kind = BreedingItemKind.valueOf(row.getString("kind"));
            int durability = row.getInt("durability");
            int gain = row.getInt("gain");
            breedingItems.put(templateId, gain == 0 ? new BreedingItem(templateId, kind, durability)
                    : new BreedingItem(templateId, kind, durability, gain));
        });
        Map<Integer, Map<Integer, BreedingItem>> fixtures = new HashMap<>();
        jdbc.query("SELECT map_id, cell_id, template_id FROM mount_park_fixtures", row -> {
            fixtures.computeIfAbsent(row.getInt("map_id"), id -> new HashMap<>())
                    .put(row.getInt("cell_id"), breedingItems.get(row.getInt("template_id")));
        });
        Map<Integer, MountPark> parks = new HashMap<>();
        jdbc.query("SELECT map_id, cell_id, size, spawn_cell_id, price FROM mount_parks", row -> {
            int mapId = row.getInt("map_id");
            parks.put(mapId, new MountPark(mapId, row.getInt("cell_id"), row.getInt("size"),
                    row.getInt("spawn_cell_id"), row.getLong("price"), fixtures.getOrDefault(mapId, Map.of())));
        });
        List<MountCrossings.Crossing> crossings = jdbc.query(
                "SELECT first_model_id, second_model_id, child_model_id FROM mount_crossings",
                (row, rowNumber) -> new MountCrossings.Crossing(row.getInt("first_model_id"),
                        row.getInt("second_model_id"), row.getInt("child_model_id")));
        Map<Integer, Long> floors = new HashMap<>();
        jdbc.query("SELECT level, experience FROM mount_experience_levels", row -> {
            floors.put(row.getInt("level"), row.getLong("experience"));
        });
        return new Catalog(Map.copyOf(models), Map.copyOf(parks), Map.copyOf(breedingItems),
                new MountCrossings(crossings),
                floors.isEmpty() ? ExperienceTable.empty() : ExperienceTable.of(floors));
    }

    private record Catalog(Map<Integer, MountModel> models, Map<Integer, MountPark> parks,
                           Map<Integer, BreedingItem> breedingItems, MountCrossings crossings,
                           ExperienceTable experience) {
    }
}
