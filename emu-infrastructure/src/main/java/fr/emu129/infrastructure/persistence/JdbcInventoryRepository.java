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

import fr.emu129.application.port.out.InventoryRepository;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.item.ItemTemplate;

/**
 * Objets des personnages, dans la sauvegarde ; leurs modèles viennent de la base monde. SQL standard
 * uniquement : identique sur SQLite et PostgreSQL.
 */
public final class JdbcInventoryRepository implements InventoryRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(JdbcInventoryRepository.class);

    private final JdbcClient jdbc;
    private final JdbcItemTemplateRepository templates;

    public JdbcInventoryRepository(JdbcClient jdbc, JdbcItemTemplateRepository templates) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
        this.templates = Objects.requireNonNull(templates, "templates");
    }

    @Override
    public Inventory load(CharacterId owner) {
        Map<Long, List<ItemEffect>> effects = new HashMap<>();
        jdbc.sql("""
                        SELECT e.item_id, e.effect_id, e.min_value, e.max_value
                        FROM character_item_effects e JOIN character_items i ON i.id = e.item_id
                        WHERE i.character_id = ? ORDER BY e.item_id, e.position""")
                .param(owner.value())
                .query((RowCallbackHandler) row -> effects.computeIfAbsent(row.getLong("item_id"),
                                id -> new ArrayList<>())
                        .add(new ItemEffect(row.getInt("effect_id"), row.getInt("min_value"),
                                row.getInt("max_value"))));
        List<StoredItem> stored = jdbc.sql("""
                        SELECT id, template_id, quantity, position FROM character_items
                        WHERE character_id = ? ORDER BY id""")
                .param(owner.value())
                .query((row, rowNumber) -> {
                    int position = row.getInt("position");
                    Optional<EquipmentSlot> slot = row.wasNull() ? Optional.empty() : EquipmentSlot.fromPosition(position);
                    return new StoredItem(row.getLong("id"), row.getInt("template_id"), row.getInt("quantity"), slot);
                })
                .list();
        Map<Integer, ItemTemplate> known = templates.findByIds(stored.stream().map(StoredItem::templateId).toList());
        List<Item> items = new ArrayList<>(stored.size());
        for (StoredItem item : stored) {
            ItemTemplate template = known.get(item.templateId());
            if (template == null) {
                LOGGER.warn("Item {} of character {} ignored: template {} is not in the world database",
                        item.id(), owner.value(), item.templateId());
            } else {
                items.add(new Item(new ItemId(item.id()), template, item.quantity(), item.slot(),
                        effects.getOrDefault(item.id(), List.of())));
            }
        }
        return new Inventory(items);
    }

    @Override
    public Item add(CharacterId owner, ItemDraft draft) {
        long id = jdbc.sql("""
                        INSERT INTO character_items (character_id, template_id, quantity, position)
                        VALUES (?, ?, ?, ?)
                        RETURNING id""")
                .params(owner.value(), draft.template().id(), draft.quantity(), positionOf(draft.slot()))
                .query(Long.class)
                .single();
        insertEffects(id, draft.effects());
        return draft.withId(new ItemId(id));
    }

    @Override
    public void updateEffects(ItemId id, List<ItemEffect> effects) {
        jdbc.sql("DELETE FROM character_item_effects WHERE item_id = ?").param(id.value()).update();
        insertEffects(id.value(), effects);
    }

    private void insertEffects(long itemId, List<ItemEffect> effects) {
        for (int position = 0; position < effects.size(); position++) {
            ItemEffect effect = effects.get(position);
            jdbc.sql("""
                            INSERT INTO character_item_effects (item_id, position, effect_id, min_value, max_value)
                            VALUES (?, ?, ?, ?, ?)""")
                    .params(itemId, position, effect.effectId(), effect.min(), effect.max())
                    .update();
        }
    }

    @Override
    public void updateQuantity(ItemId id, int quantity) {
        jdbc.sql("UPDATE character_items SET quantity = ? WHERE id = ?").params(quantity, id.value()).update();
    }

    @Override
    public void move(ItemId id, Optional<EquipmentSlot> slot) {
        jdbc.sql("UPDATE character_items SET position = ? WHERE id = ?")
                .params(positionOf(slot), id.value())
                .update();
    }

    @Override
    public void delete(ItemId id) {
        jdbc.sql("DELETE FROM character_item_effects WHERE item_id = ?").param(id.value()).update();
        jdbc.sql("DELETE FROM character_items WHERE id = ?").param(id.value()).update();
    }

    private static Integer positionOf(Optional<EquipmentSlot> slot) {
        return slot.map(EquipmentSlot::position).orElse(null);
    }

    private record StoredItem(long id, int templateId, int quantity, Optional<EquipmentSlot> slot) {
    }
}
