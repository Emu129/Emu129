package fr.emu129.infrastructure.persistence;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;

import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.domain.item.ItemConditions;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemSet;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;

/** Modèles d'objets de la base monde, gardés en mémoire une fois lus : ils ne changent pas en cours de route. */
public final class JdbcItemTemplateRepository implements ItemTemplateRepository {

    private static final String SELECT = """
            SELECT t.id, t.name, t.type_id, y.super_type_id, t.level, t.weight, t.price, c.expression
            FROM item_templates t JOIN item_types y ON y.id = t.type_id
            LEFT JOIN item_template_conditions c ON c.template_id = t.id""";

    private static final Logger LOGGER = LoggerFactory.getLogger(JdbcItemTemplateRepository.class);

    private final JdbcTemplate jdbc;
    private final Map<Integer, ItemTemplate> cache = new ConcurrentHashMap<>();

    public JdbcItemTemplateRepository(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public Optional<ItemTemplate> findById(int id) {
        return Optional.ofNullable(findByIds(Set.of(id)).get(id));
    }

    @Override
    public List<ItemTemplate> findSoldBy(int npcTemplateId) {
        List<Integer> ids = jdbc.queryForList(
                "SELECT item_template_id FROM npc_sales WHERE npc_template_id = ? ORDER BY position",
                Integer.class, npcTemplateId);
        Map<Integer, ItemTemplate> found = findByIds(ids);
        return ids.stream().map(found::get).filter(Objects::nonNull).toList();
    }

    @Override
    public Optional<ItemSet> findSet(int setId) {
        return loadSets("WHERE s.id = ?", setId).stream().findFirst();
    }

    @Override
    public List<ItemSet> findSetsNamed(String text) {
        return loadSets("").stream().filter(set -> set.isNamed(text)).toList();
    }

    private List<ItemSet> loadSets(String where, Object... arguments) {
        Map<Integer, String> names = new LinkedHashMap<>();
        Map<Integer, List<Integer>> items = new HashMap<>();
        jdbc.query("""
                SELECT s.id, s.name, i.item_template_id FROM item_sets s
                LEFT JOIN item_set_items i ON i.set_id = s.id
                """ + where + " ORDER BY s.id, i.position", (RowCallbackHandler) row -> {
                    int id = row.getInt("id");
                    names.put(id, row.getString("name"));
                    List<Integer> templates = items.computeIfAbsent(id, key -> new ArrayList<>());
                    int templateId = row.getInt("item_template_id");
                    if (!row.wasNull()) {
                        templates.add(templateId);
                    }
                }, arguments);
        return names.entrySet().stream()
                .map(entry -> new ItemSet(entry.getKey(), entry.getValue(), items.get(entry.getKey())))
                .toList();
    }

    /** Modèles trouvés, par identifiant ; les inconnus sont absents. */
    public Map<Integer, ItemTemplate> findByIds(Collection<Integer> ids) {
        Map<Integer, ItemTemplate> found = new HashMap<>();
        List<Integer> missing = new ArrayList<>();
        for (Integer id : ids) {
            ItemTemplate cached = cache.get(id);
            if (cached == null) {
                missing.add(id);
            } else {
                found.put(id, cached);
            }
        }
        if (!missing.isEmpty()) {
            List<ItemTemplate> loaded = load(" WHERE t.id IN (" + SqlLists.placeholders(missing) + ")",
                    missing.toArray());
            loaded.forEach(template -> {
                cache.put(template.id(), template);
                found.put(template.id(), template);
            });
        }
        return found;
    }

    /** Conditions lues ; une expression illisible est ignorée (l'objet n'a plus que son niveau requis). */
    private static ItemConditions conditions(int templateId, String expression) {
        if (expression == null) {
            return ItemConditions.NONE;
        }
        try {
            return ItemConditions.parse(expression);
        } catch (IllegalArgumentException e) {
            LOGGER.warn("Item template {}: unreadable conditions ignored ({})", templateId, e.getMessage());
            return ItemConditions.NONE;
        }
    }

    private List<ItemTemplate> load(String where, Object... arguments) {
        Map<Integer, List<ItemEffect>> effects = new HashMap<>();
        jdbc.query("SELECT template_id, effect_id, min_value, max_value FROM item_template_effects "
                        + "WHERE template_id IN (SELECT t.id FROM item_templates t" + where + ") "
                        + "ORDER BY template_id, position",
                (RowCallbackHandler) row -> effects.computeIfAbsent(row.getInt("template_id"), id -> new ArrayList<>())
                        .add(new ItemEffect(row.getInt("effect_id"), row.getInt("min_value"),
                                row.getInt("max_value"))),
                arguments);
        Map<Integer, ItemTemplate> templates = new LinkedHashMap<>();
        jdbc.query(SELECT + where + " ORDER BY t.id",
                (RowCallbackHandler) row -> {
                    int id = row.getInt("id");
                    templates.put(id, new ItemTemplate(id, row.getString("name"), row.getInt("type_id"),
                            ItemSuperType.fromId(row.getInt("super_type_id")).orElse(ItemSuperType.OTHER),
                            row.getInt("level"), row.getInt("weight"), row.getInt("price"), effects.getOrDefault(id, List.of()),
                            conditions(id, row.getString("expression"))));
                },
                arguments);
        return List.copyOf(templates.values());
    }
}
