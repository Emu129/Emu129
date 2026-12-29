package fr.emu129.infrastructure.persistence;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.item.ItemTemplate;

/**
 * Objets rangés hors des sacs (coffres en banque, dragodindes) : une table d'objets et une table de leurs effets,
 * dans la sauvegarde ; les modèles viennent de la base monde. SQL standard uniquement : identique sur SQLite et
 * PostgreSQL.
 */
final class StoredItems {

    private static final Logger LOGGER = LoggerFactory.getLogger(StoredItems.class);

    private final JdbcClient jdbc;
    private final ItemTemplateRepository templates;
    private final String itemTable;
    private final String effectTable;
    private final String ownerColumn;

    /** Les noms viennent du code, jamais d'un joueur : ils sont écrits tels quels dans les requêtes. */
    StoredItems(JdbcClient jdbc, ItemTemplateRepository templates, String itemTable, String effectTable,
                String ownerColumn) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
        this.templates = Objects.requireNonNull(templates, "templates");
        this.itemTable = Objects.requireNonNull(itemTable, "itemTable");
        this.effectTable = Objects.requireNonNull(effectTable, "effectTable");
        this.ownerColumn = Objects.requireNonNull(ownerColumn, "ownerColumn");
    }

    Inventory load(long owner) {
        Map<Long, List<ItemEffect>> effects = new HashMap<>();
        jdbc.sql("""
                        SELECT e.item_id, e.effect_id, e.min_value, e.max_value, e.text_value
                        FROM %s e JOIN %s i ON i.id = e.item_id
                        WHERE i.%s = ? ORDER BY e.item_id, e.position""".formatted(effectTable, itemTable, ownerColumn))
                .param(owner)
                .query((RowCallbackHandler) row -> effects.computeIfAbsent(row.getLong("item_id"),
                                id -> new ArrayList<>())
                        .add(EffectRows.read(row)));
        List<StoredItem> stored = jdbc.sql("SELECT id, template_id, quantity FROM %s WHERE %s = ? ORDER BY id"
                        .formatted(itemTable, ownerColumn))
                .param(owner)
                .query((row, rowNumber) -> new StoredItem(row.getLong("id"), row.getInt("template_id"),
                        row.getInt("quantity")))
                .list();
        Map<Integer, ItemTemplate> known = templates.findByIds(stored.stream().map(StoredItem::templateId).toList());
        List<Item> items = new ArrayList<>(stored.size());
        for (StoredItem item : stored) {
            ItemTemplate template = known.get(item.templateId());
            if (template == null) {
                LOGGER.warn("Item {} of {} {} ignored: template {} is not in the world database",
                        item.id(), itemTable, owner, item.templateId());
            } else {
                items.add(new Item(new ItemId(item.id()), template, item.quantity(), Optional.empty(),
                        effects.getOrDefault(item.id(), List.of())));
            }
        }
        return new Inventory(items);
    }

    Item add(long owner, ItemDraft draft) {
        long id = jdbc.sql("INSERT INTO %s (%s, template_id, quantity) VALUES (?, ?, ?) RETURNING id"
                        .formatted(itemTable, ownerColumn))
                .params(owner, draft.template().id(), draft.quantity())
                .query(Long.class)
                .single();
        List<ItemEffect> effects = draft.effects();
        for (int position = 0; position < effects.size(); position++) {
            ItemEffect effect = effects.get(position);
            jdbc.sql("""
                            INSERT INTO %s (item_id, position, effect_id, min_value, max_value, text_value)
                            VALUES (?, ?, ?, ?, ?, ?)""".formatted(effectTable))
                    .params(id, position, effect.effectId(), effect.min(), effect.max(), effect.text())
                    .update();
        }
        return new Item(new ItemId(id), draft.template(), draft.quantity(), Optional.empty(), effects);
    }

    void updateQuantity(ItemId id, int quantity) {
        jdbc.sql("UPDATE %s SET quantity = ? WHERE id = ?".formatted(itemTable)).params(quantity, id.value()).update();
    }

    void delete(ItemId id) {
        jdbc.sql("DELETE FROM %s WHERE item_id = ?".formatted(effectTable)).param(id.value()).update();
        jdbc.sql("DELETE FROM %s WHERE id = ?".formatted(itemTable)).param(id.value()).update();
    }

    private record StoredItem(long id, int templateId, int quantity) {
    }
}
