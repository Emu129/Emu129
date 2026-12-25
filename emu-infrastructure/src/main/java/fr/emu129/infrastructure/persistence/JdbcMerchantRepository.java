package fr.emu129.infrastructure.persistence;

import java.time.Clock;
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

import fr.emu129.application.port.out.MerchantRepository;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.merchant.MerchantStand;
import fr.emu129.domain.merchant.Shop;
import fr.emu129.domain.merchant.ShopItem;
import fr.emu129.domain.world.Orientation;

/**
 * Magasins et étals des marchands, dans la sauvegarde ; les modèles des objets viennent de la base monde. SQL
 * standard uniquement : identique sur SQLite et PostgreSQL.
 */
public final class JdbcMerchantRepository implements MerchantRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(JdbcMerchantRepository.class);

    private final JdbcClient jdbc;
    private final JdbcItemTemplateRepository templates;
    private final Clock clock;

    public JdbcMerchantRepository(JdbcClient jdbc, JdbcItemTemplateRepository templates, Clock clock) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
        this.templates = Objects.requireNonNull(templates, "templates");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public Shop shopOf(CharacterId owner) {
        Map<Long, List<ItemEffect>> effects = new HashMap<>();
        jdbc.sql("""
                        SELECT e.item_id, e.effect_id, e.min_value, e.max_value
                        FROM shop_item_effects e JOIN shop_items i ON i.id = e.item_id
                        WHERE i.character_id = ? ORDER BY e.item_id, e.position""")
                .param(owner.value())
                .query((RowCallbackHandler) row -> effects.computeIfAbsent(row.getLong("item_id"),
                                id -> new ArrayList<>())
                        .add(new ItemEffect(row.getInt("effect_id"), row.getInt("min_value"),
                                row.getInt("max_value"))));
        List<StoredItem> stored = jdbc.sql("""
                        SELECT id, template_id, quantity, unit_price FROM shop_items
                        WHERE character_id = ? ORDER BY id""")
                .param(owner.value())
                .query((row, rowNumber) -> new StoredItem(row.getLong("id"), row.getInt("template_id"),
                        row.getInt("quantity"), row.getLong("unit_price")))
                .list();
        Map<Integer, ItemTemplate> known = templates.findByIds(stored.stream().map(StoredItem::templateId).toList());
        List<ShopItem> items = new ArrayList<>(stored.size());
        for (StoredItem item : stored) {
            ItemTemplate template = known.get(item.templateId());
            if (template == null) {
                LOGGER.warn("Shop item {} of character {} ignored: template {} is not in the world database",
                        item.id(), owner.value(), item.templateId());
            } else {
                items.add(new ShopItem(new Item(new ItemId(item.id()), template, item.quantity(), Optional.empty(),
                        effects.getOrDefault(item.id(), List.of())), item.unitPrice()));
            }
        }
        return new Shop(items);
    }

    @Override
    public ShopItem add(CharacterId owner, ItemDraft draft, long unitPrice) {
        long id = jdbc.sql("""
                        INSERT INTO shop_items (character_id, template_id, quantity, unit_price)
                        VALUES (?, ?, ?, ?)
                        RETURNING id""")
                .params(owner.value(), draft.template().id(), draft.quantity(), unitPrice)
                .query(Long.class)
                .single();
        List<ItemEffect> effects = draft.effects();
        for (int position = 0; position < effects.size(); position++) {
            ItemEffect effect = effects.get(position);
            jdbc.sql("""
                            INSERT INTO shop_item_effects (item_id, position, effect_id, min_value, max_value)
                            VALUES (?, ?, ?, ?, ?)""")
                    .params(id, position, effect.effectId(), effect.min(), effect.max())
                    .update();
        }
        return new ShopItem(draft.withId(new ItemId(id)), unitPrice);
    }

    @Override
    public void update(ItemId id, int quantity, long unitPrice) {
        jdbc.sql("UPDATE shop_items SET quantity = ?, unit_price = ? WHERE id = ?")
                .params(quantity, unitPrice, id.value())
                .update();
    }

    @Override
    public void remove(ItemId id) {
        jdbc.sql("DELETE FROM shop_item_effects WHERE item_id = ?").param(id.value()).update();
        jdbc.sql("DELETE FROM shop_items WHERE id = ?").param(id.value()).update();
    }

    @Override
    public Optional<MerchantStand> standOf(CharacterId owner) {
        return stands("character_id", owner.value()).stream().findFirst();
    }

    @Override
    public List<MerchantStand> standsOn(int mapId) {
        return stands("map_id", mapId);
    }

    /** La colonne est écrite dans cette classe, jamais fournie par un joueur. */
    private List<MerchantStand> stands(String column, long value) {
        return jdbc.sql("SELECT character_id, map_id, cell_id, orientation FROM merchant_stands WHERE " + column
                        + " = ? ORDER BY opened_at, character_id")
                .param(value)
                .query((row, rowNumber) -> new MerchantStand(new CharacterId(row.getLong("character_id")),
                        new MapPosition(row.getInt("map_id"), row.getInt("cell_id")),
                        Orientation.fromId(row.getInt("orientation")).orElse(Orientation.DEFAULT)))
                .list();
    }

    @Override
    public void openStand(MerchantStand stand) {
        closeStand(stand.owner());
        jdbc.sql("""
                        INSERT INTO merchant_stands (character_id, map_id, cell_id, orientation, opened_at)
                        VALUES (?, ?, ?, ?, ?)""")
                .params(stand.owner().value(), stand.position().mapId(), stand.position().cellId(),
                        stand.orientation().id(), clock.millis())
                .update();
    }

    @Override
    public void closeStand(CharacterId owner) {
        jdbc.sql("DELETE FROM merchant_stands WHERE character_id = ?").param(owner.value()).update();
    }

    @Override
    public void addEarnings(CharacterId owner, long kamas) {
        jdbc.sql("UPDATE characters SET shop_kamas = shop_kamas + ? WHERE id = ?").params(kamas, owner.value())
                .update();
    }

    @Override
    public long takeEarnings(CharacterId owner) {
        long earned = jdbc.sql("SELECT shop_kamas FROM characters WHERE id = ?").param(owner.value())
                .query(Long.class).optional().orElse(0L);
        if (earned > 0) {
            jdbc.sql("UPDATE characters SET shop_kamas = 0 WHERE id = ?").param(owner.value()).update();
        }
        return earned;
    }

    private record StoredItem(long id, int templateId, int quantity, long unitPrice) {
    }
}
