package fr.emu129.application.service.bot;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.out.InventoryRepository;
import fr.emu129.domain.bot.BotProfile;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemId;

/** Les inventaires, bots compris. */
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
        bots.give(owner, added);
        return added;
    }

    @Override
    public void updateQuantity(ItemId id, int quantity) {
        if (BotRoster.owns(id)) {
            bots.change(id, item -> new Item(id, item.template(), quantity, item.slot(), item.effects()));
        } else {
            players.updateQuantity(id, quantity);
        }
    }

    @Override
    public void move(ItemId id, Optional<EquipmentSlot> slot) {
        if (BotRoster.owns(id)) {
            bots.change(id, item -> new Item(id, item.template(), item.quantity(), slot, item.effects()));
        } else {
            players.move(id, slot);
        }
    }

    @Override
    public void updateEffects(ItemId id, List<ItemEffect> effects) {
        if (BotRoster.owns(id)) {
            bots.change(id, item -> new Item(id, item.template(), item.quantity(), item.slot(), effects));
        } else {
            players.updateEffects(id, effects);
        }
    }

    @Override
    public void delete(ItemId id) {
        if (BotRoster.owns(id)) {
            bots.take(id);
        } else {
            players.delete(id);
        }
    }
}
