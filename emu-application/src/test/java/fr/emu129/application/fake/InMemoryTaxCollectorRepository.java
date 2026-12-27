package fr.emu129.application.fake;

import java.time.Instant;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import fr.emu129.application.port.out.TaxCollectorRepository;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.guild.GuildId;
import fr.emu129.domain.guild.TaxCollector;
import fr.emu129.domain.guild.TaxCollectorId;
import fr.emu129.domain.guild.TaxCollectorName;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemId;

public final class InMemoryTaxCollectorRepository implements TaxCollectorRepository {

    private final Map<TaxCollectorId, TaxCollector> collectors = new LinkedHashMap<>();
    private final Map<ItemId, Item> items = new LinkedHashMap<>();
    private final Map<ItemId, TaxCollectorId> owners = new HashMap<>();
    private final Map<Integer, Instant> rests = new HashMap<>();
    private long nextId = 1;
    /** Loin des identifiants des sacs, pour qu'un test ne les confonde pas par hasard. */
    private long nextItemId = 9_000;

    @Override
    public Optional<TaxCollector> find(TaxCollectorId id) {
        return Optional.ofNullable(collectors.get(id));
    }

    @Override
    public Optional<TaxCollector> onMap(int mapId) {
        return collectors.values().stream().filter(collector -> collector.position().mapId() == mapId).findFirst();
    }

    @Override
    public List<TaxCollector> ofGuild(GuildId guildId) {
        return collectors.values().stream().filter(collector -> collector.guildId().equals(guildId)).toList();
    }

    @Override
    public TaxCollector add(GuildId guildId, TaxCollectorName name, PlayerCharacter owner, MapPosition position,
                            Instant hiredAt) {
        TaxCollector collector = new TaxCollector(new TaxCollectorId(nextId++), guildId, name, owner.id(),
                owner.name().value(), position, hiredAt, 0, 0);
        collectors.put(collector.id(), collector);
        return collector;
    }

    @Override
    public void remove(TaxCollectorId id) {
        collectors.remove(id);
        owners.values().removeIf(id::equals);
        items.keySet().retainAll(owners.keySet());
    }

    @Override
    public void updateGains(TaxCollectorId id, long experience, long kamas) {
        collectors.computeIfPresent(id, (key, old) -> new TaxCollector(id, old.guildId(), old.name(), old.ownerId(),
                old.ownerName(), old.position(), old.hiredAt(), experience, kamas));
    }

    @Override
    public Inventory itemsOf(TaxCollectorId id) {
        return new Inventory(items.values().stream().filter(item -> id.equals(owners.get(item.id()))).toList());
    }

    @Override
    public Item addItem(TaxCollectorId id, ItemDraft draft) {
        Item item = new Item(new ItemId(nextItemId++), draft.template(), draft.quantity(), Optional.empty(),
                draft.effects());
        items.put(item.id(), item);
        owners.put(item.id(), id);
        return item;
    }

    @Override
    public void updateItemQuantity(ItemId id, int quantity) {
        items.computeIfPresent(id, (key, item) ->
                new Item(id, item.template(), quantity, item.slot(), item.effects()));
    }

    @Override
    public void removeItem(ItemId id) {
        items.remove(id);
        owners.remove(id);
    }

    @Override
    public Optional<Instant> restEndOn(int mapId) {
        return Optional.ofNullable(rests.get(mapId));
    }

    @Override
    public void restOn(int mapId, Instant until) {
        rests.put(mapId, until);
    }
}
