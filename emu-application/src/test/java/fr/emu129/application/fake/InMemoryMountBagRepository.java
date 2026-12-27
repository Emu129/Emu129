package fr.emu129.application.fake;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import fr.emu129.application.port.out.MountBagRepository;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.mount.MountId;

public final class InMemoryMountBagRepository implements MountBagRepository {

    private final Map<ItemId, Item> items = new LinkedHashMap<>();
    private final Map<ItemId, MountId> owners = new LinkedHashMap<>();
    /** Loin des identifiants des sacs, pour qu'un test ne les confonde pas par hasard. */
    private long nextId = 5_000;

    @Override
    public Inventory load(MountId mount) {
        List<Item> carried = new ArrayList<>();
        items.values().stream().filter(item -> owners.get(item.id()).equals(mount)).forEach(carried::add);
        return new Inventory(carried);
    }

    @Override
    public Item add(MountId mount, ItemDraft draft) {
        Item item = new Item(new ItemId(nextId++), draft.template(), draft.quantity(), Optional.empty(),
                draft.effects());
        items.put(item.id(), item);
        owners.put(item.id(), mount);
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
}
