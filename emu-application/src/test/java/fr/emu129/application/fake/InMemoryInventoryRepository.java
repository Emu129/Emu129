package fr.emu129.application.fake;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import fr.emu129.application.port.out.InventoryRepository;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemId;

public final class InMemoryInventoryRepository implements InventoryRepository {

    private final Map<ItemId, Item> items = new ConcurrentHashMap<>();
    private final Map<ItemId, CharacterId> owners = new ConcurrentHashMap<>();
    private final AtomicLong nextId = new AtomicLong(1);

    @Override
    public Inventory load(CharacterId owner) {
        List<Item> owned = new ArrayList<>();
        items.values().stream()
                .filter(item -> owners.get(item.id()).equals(owner))
                .sorted((first, second) -> Long.compare(first.id().value(), second.id().value()))
                .forEach(owned::add);
        return new Inventory(owned);
    }

    @Override
    public Item add(CharacterId owner, ItemDraft draft) {
        Item item = draft.withId(new ItemId(nextId.getAndIncrement()));
        items.put(item.id(), item);
        owners.put(item.id(), owner);
        return item;
    }

    @Override
    public void updateQuantity(ItemId id, int quantity) {
        items.computeIfPresent(id, (key, item) -> new Item(id, item.template(), quantity, item.slot(), item.effects()));
    }

    @Override
    public void move(ItemId id, Optional<EquipmentSlot> slot) {
        items.computeIfPresent(id, (key, item) -> new Item(id, item.template(), item.quantity(), slot, item.effects()));
    }

    @Override
    public void updateEffects(ItemId id, List<ItemEffect> effects) {
        items.computeIfPresent(id, (key, item) -> new Item(id, item.template(), item.quantity(), item.slot(), effects));
    }

    @Override
    public void delete(ItemId id) {
        items.remove(id);
        owners.remove(id);
    }
}
