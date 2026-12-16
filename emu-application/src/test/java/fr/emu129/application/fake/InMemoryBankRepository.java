package fr.emu129.application.fake;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import fr.emu129.application.port.out.BankRepository;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.bank.Bank;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemId;

public final class InMemoryBankRepository implements BankRepository {

    private final Map<ItemId, Item> items = new ConcurrentHashMap<>();
    private final Map<ItemId, AccountId> owners = new ConcurrentHashMap<>();
    private final Map<AccountId, Kamas> kamas = new ConcurrentHashMap<>();
    /** Loin des identifiants des sacs, pour qu'un test ne les confonde pas par hasard. */
    private final AtomicLong nextId = new AtomicLong(1_000);

    @Override
    public Bank load(AccountId owner) {
        List<Item> stored = new ArrayList<>();
        items.values().stream()
                .filter(item -> owners.get(item.id()).equals(owner))
                .sorted((first, second) -> Long.compare(first.id().value(), second.id().value()))
                .forEach(stored::add);
        return new Bank(new Inventory(stored), kamas.getOrDefault(owner, Kamas.ZERO));
    }

    @Override
    public Item add(AccountId owner, ItemDraft draft) {
        Item item = new Item(new ItemId(nextId.getAndIncrement()), draft.template(), draft.quantity(),
                Optional.empty(), draft.effects());
        items.put(item.id(), item);
        owners.put(item.id(), owner);
        return item;
    }

    @Override
    public void updateQuantity(ItemId id, int quantity) {
        items.computeIfPresent(id, (key, item) -> new Item(id, item.template(), quantity, item.slot(), item.effects()));
    }

    @Override
    public void delete(ItemId id) {
        items.remove(id);
        owners.remove(id);
    }

    @Override
    public void updateKamas(AccountId owner, Kamas amount) {
        kamas.put(owner, amount);
    }
}
