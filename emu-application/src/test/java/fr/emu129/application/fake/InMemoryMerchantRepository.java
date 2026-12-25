package fr.emu129.application.fake;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import fr.emu129.application.port.out.MerchantRepository;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.merchant.MerchantStand;
import fr.emu129.domain.merchant.Shop;
import fr.emu129.domain.merchant.ShopItem;

public final class InMemoryMerchantRepository implements MerchantRepository {

    private final Map<ItemId, ShopItem> items = new LinkedHashMap<>();
    private final Map<ItemId, CharacterId> owners = new HashMap<>();
    private final Map<CharacterId, MerchantStand> stands = new LinkedHashMap<>();
    private final Map<CharacterId, Long> earnings = new HashMap<>();
    private long nextId = 9_000;

    @Override
    public Shop shopOf(CharacterId owner) {
        return new Shop(items.values().stream().filter(found -> owners.get(found.item().id()).equals(owner)).toList());
    }

    @Override
    public ShopItem add(CharacterId owner, ItemDraft draft, long unitPrice) {
        ShopItem added = new ShopItem(draft.withId(new ItemId(nextId++)), unitPrice);
        items.put(added.item().id(), added);
        owners.put(added.item().id(), owner);
        return added;
    }

    @Override
    public void update(ItemId id, int quantity, long unitPrice) {
        items.computeIfPresent(id, (key, found) -> new ShopItem(new Item(id, found.item().template(), quantity,
                Optional.empty(), found.item().effects()), unitPrice));
    }

    @Override
    public void remove(ItemId id) {
        items.remove(id);
    }

    @Override
    public Optional<MerchantStand> standOf(CharacterId owner) {
        return Optional.ofNullable(stands.get(owner));
    }

    @Override
    public List<MerchantStand> standsOn(int mapId) {
        return stands.values().stream().filter(stand -> stand.position().mapId() == mapId).toList();
    }

    @Override
    public void openStand(MerchantStand stand) {
        stands.put(stand.owner(), stand);
    }

    @Override
    public void closeStand(CharacterId owner) {
        stands.remove(owner);
    }

    @Override
    public void addEarnings(CharacterId owner, long kamas) {
        earnings.merge(owner, kamas, Long::sum);
    }

    @Override
    public long takeEarnings(CharacterId owner) {
        Long earned = earnings.remove(owner);
        return earned == null ? 0 : earned;
    }
}
