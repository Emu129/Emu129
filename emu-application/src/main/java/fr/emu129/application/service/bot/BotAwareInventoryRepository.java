package fr.emu129.application.service.bot;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.UnaryOperator;

import fr.emu129.application.port.out.InventoryRepository;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemId;

/** Les inventaires, bots compris : ce que porte un bot reste en mémoire et disparaît avec lui. */
public final class BotAwareInventoryRepository implements InventoryRepository {

    private final InventoryRepository players;
    private final BotRoster bots;

    public BotAwareInventoryRepository(InventoryRepository players, BotRoster bots) {
        this.players = Objects.requireNonNull(players, "players");
        this.bots = Objects.requireNonNull(bots, "bots");
    }

    @Override
    public Inventory load(CharacterId owner) {
        return owner.isBot() ? bots.find(owner).map(BotProfile::inventory).orElse(Inventory.EMPTY)
                : players.load(owner);
    }

    @Override
    public Item add(CharacterId owner, ItemDraft draft) {
        if (!owner.isBot()) {
            return players.add(owner, draft);
        }
        Item added = draft.withId(bots.newItemId());
        bots.update(owner, profile -> {
            List<Item> items = new ArrayList<>(profile.inventory().items());
            items.add(added);
            return profile.carrying(new Inventory(items));
        });
        return added;
    }

    @Override
    public void updateQuantity(ItemId id, int quantity) {
        if (BotRoster.owns(id)) {
            change(id, item -> new Item(id, item.template(), quantity, item.slot(), item.effects()));
        } else {
            players.updateQuantity(id, quantity);
        }
    }

    @Override
    public void move(ItemId id, Optional<EquipmentSlot> slot) {
        if (BotRoster.owns(id)) {
            change(id, item -> new Item(id, item.template(), item.quantity(), slot, item.effects()));
        } else {
            players.move(id, slot);
        }
    }

    @Override
    public void updateEffects(ItemId id, List<ItemEffect> effects) {
        if (BotRoster.owns(id)) {
            change(id, item -> new Item(id, item.template(), item.quantity(), item.slot(), effects));
        } else {
            players.updateEffects(id, effects);
        }
    }

    @Override
    public void delete(ItemId id) {
        if (BotRoster.owns(id)) {
            ownerOf(id).ifPresent(owner -> bots.update(owner, profile -> profile.carrying(new Inventory(
                    profile.inventory().items().stream().filter(item -> !item.id().equals(id)).toList()))));
        } else {
            players.delete(id);
        }
    }

    private void change(ItemId id, UnaryOperator<Item> change) {
        ownerOf(id).ifPresent(owner -> bots.update(owner, profile -> profile.carrying(new Inventory(
                profile.inventory().items().stream().map(item -> item.id().equals(id) ? change.apply(item) : item)
                        .toList()))));
    }

    private Optional<CharacterId> ownerOf(ItemId id) {
        return bots.all().stream().filter(profile -> profile.inventory().find(id).isPresent())
                .map(profile -> profile.character().id()).findFirst();
    }
}
