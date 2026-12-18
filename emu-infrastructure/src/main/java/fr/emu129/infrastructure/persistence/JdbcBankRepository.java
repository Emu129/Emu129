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

import fr.emu129.application.port.out.BankRepository;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.bank.Bank;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.item.ItemTemplate;

/**
 * Coffres en banque des comptes, dans la sauvegarde ; les modèles des objets viennent de la base monde. SQL
 * standard uniquement : identique sur SQLite et PostgreSQL.
 */
public final class JdbcBankRepository implements BankRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(JdbcBankRepository.class);

    private final JdbcClient jdbc;
    private final JdbcItemTemplateRepository templates;

    public JdbcBankRepository(JdbcClient jdbc, JdbcItemTemplateRepository templates) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
        this.templates = Objects.requireNonNull(templates, "templates");
    }

    @Override
    public Bank load(AccountId owner) {
        long kamas = jdbc.sql("SELECT bank_kamas FROM accounts WHERE id = ?")
                .param(owner.value())
                .query(Long.class)
                .optional()
                .orElse(0L);
        Map<Long, List<ItemEffect>> effects = new HashMap<>();
        jdbc.sql("""
                        SELECT e.item_id, e.effect_id, e.min_value, e.max_value
                        FROM bank_item_effects e JOIN bank_items i ON i.id = e.item_id
                        WHERE i.account_id = ? ORDER BY e.item_id, e.position""")
                .param(owner.value())
                .query((RowCallbackHandler) row -> effects.computeIfAbsent(row.getLong("item_id"),
                                id -> new ArrayList<>())
                        .add(new ItemEffect(row.getInt("effect_id"), row.getInt("min_value"),
                                row.getInt("max_value"))));
        List<StoredItem> stored = jdbc.sql("""
                        SELECT id, template_id, quantity FROM bank_items
                        WHERE account_id = ? ORDER BY id""")
                .param(owner.value())
                .query((row, rowNumber) -> new StoredItem(row.getLong("id"), row.getInt("template_id"),
                        row.getInt("quantity")))
                .list();
        Map<Integer, ItemTemplate> known = templates.findByIds(stored.stream().map(StoredItem::templateId).toList());
        List<Item> items = new ArrayList<>(stored.size());
        for (StoredItem item : stored) {
            ItemTemplate template = known.get(item.templateId());
            if (template == null) {
                LOGGER.warn("Bank item {} of account {} ignored: template {} is not in the world database",
                        item.id(), owner.value(), item.templateId());
            } else {
                items.add(new Item(new ItemId(item.id()), template, item.quantity(), Optional.empty(),
                        effects.getOrDefault(item.id(), List.of())));
            }
        }
        return new Bank(new Inventory(items), new Kamas(kamas));
    }

    @Override
    public Item add(AccountId owner, ItemDraft draft) {
        long id = jdbc.sql("""
                        INSERT INTO bank_items (account_id, template_id, quantity)
                        VALUES (?, ?, ?)
                        RETURNING id""")
                .params(owner.value(), draft.template().id(), draft.quantity())
                .query(Long.class)
                .single();
        List<ItemEffect> effects = draft.effects();
        for (int position = 0; position < effects.size(); position++) {
            ItemEffect effect = effects.get(position);
            jdbc.sql("""
                            INSERT INTO bank_item_effects (item_id, position, effect_id, min_value, max_value)
                            VALUES (?, ?, ?, ?, ?)""")
                    .params(id, position, effect.effectId(), effect.min(), effect.max())
                    .update();
        }
        return new Item(new ItemId(id), draft.template(), draft.quantity(), Optional.empty(), effects);
    }

    @Override
    public void updateQuantity(ItemId id, int quantity) {
        jdbc.sql("UPDATE bank_items SET quantity = ? WHERE id = ?").params(quantity, id.value()).update();
    }

    @Override
    public void delete(ItemId id) {
        jdbc.sql("DELETE FROM bank_item_effects WHERE item_id = ?").param(id.value()).update();
        jdbc.sql("DELETE FROM bank_items WHERE id = ?").param(id.value()).update();
    }

    @Override
    public void updateKamas(AccountId owner, Kamas kamas) {
        jdbc.sql("UPDATE accounts SET bank_kamas = ? WHERE id = ?").params(kamas.amount(), owner.value()).update();
    }

    private record StoredItem(long id, int templateId, int quantity) {
    }
}
