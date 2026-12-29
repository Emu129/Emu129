package fr.emu129.infrastructure.persistence;

import java.util.Objects;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.BankRepository;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.bank.Bank;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemId;

/** Coffres en banque des comptes, dans la sauvegarde. */
public final class JdbcBankRepository implements BankRepository {

    private final JdbcClient jdbc;
    private final StoredItems items;

    public JdbcBankRepository(JdbcClient jdbc, ItemTemplateRepository templates) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
        this.items = new StoredItems(jdbc, templates, "bank_items", "bank_item_effects", "account_id");
    }

    @Override
    public Bank load(AccountId owner) {
        long kamas = jdbc.sql("SELECT kamas FROM bank_kamas WHERE account_id = ?")
                .param(owner.value())
                .query(Long.class)
                .optional()
                .orElse(0L);
        return new Bank(items.load(owner.value()), new Kamas(kamas));
    }

    @Override
    public Item add(AccountId owner, ItemDraft draft) {
        return items.add(owner.value(), draft);
    }

    @Override
    public void updateQuantity(ItemId id, int quantity) {
        items.updateQuantity(id, quantity);
    }

    @Override
    public void delete(ItemId id) {
        items.delete(id);
    }

    @Override
    public void updateKamas(AccountId owner, Kamas kamas) {
        jdbc.sql("""
                        INSERT INTO bank_kamas (account_id, kamas) VALUES (?, ?)
                        ON CONFLICT (account_id) DO UPDATE SET kamas = excluded.kamas""")
                .params(owner.value(), kamas.amount())
                .update();
    }
}
