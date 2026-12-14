package fr.emu129.application.service.item;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.random.RandomGenerator;

import fr.emu129.application.port.in.item.InventoryResult;
import fr.emu129.application.port.in.item.ManageInventoryUseCase;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.character.Lives;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.InventoryChange;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.StatEffect;
import fr.emu129.domain.item.Wearer;

public final class ManageInventoryService implements ManageInventoryUseCase {

    /** Position que le client donne au sac. */
    static final int BACKPACK = -1;
    /** Sur un objet à usage unique, « +# vie » rend des points de vie (tirés dans la fourchette). */
    static final int RESTORE_LIFE_EFFECT = StatEffect.ADD_LIFE.effectId();

    private final PresenceRegistry presence;
    private final Inventories inventories;
    private final Lives lives;
    private final RandomGenerator random;

    public ManageInventoryService(PresenceRegistry presence, Inventories inventories, Lives lives,
                                  RandomGenerator random) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.lives = Objects.requireNonNull(lives, "lives");
        this.random = Objects.requireNonNull(random, "random");
    }

    @Override
    public InventoryResult moveItem(CharacterId characterId, long itemId, int position) {
        Optional<OnlinePlayer> player = presence.find(characterId);
        if (player.isEmpty()) {
            return new InventoryResult.Refused(InventoryResult.Reason.NOT_IN_GAME);
        }
        if (itemId <= 0) {
            return new InventoryResult.Refused(InventoryResult.Reason.UNKNOWN_ITEM);
        }
        Optional<EquipmentSlot> target = EquipmentSlot.fromPosition(position);
        if (target.isEmpty() && position != BACKPACK) {
            return new InventoryResult.Refused(InventoryResult.Reason.WRONG_SLOT);
        }
        Inventory inventory = inventories.of(characterId);
        Wearer wearer = player.get().character().wearer();
        return switch (inventory.move(new ItemId(itemId), target, wearer)) {
            case Inventory.MoveResult.Moved moved -> {
                Inventory after = inventories.apply(characterId, inventory, moved.changes());
                inventories.apply(characterId, after, after.unequipUnmet(wearer));
                yield new InventoryResult.Done();
            }
            case Inventory.MoveResult.Refused refused -> new InventoryResult.Refused(switch (refused.reason()) {
                case UNKNOWN_ITEM -> InventoryResult.Reason.UNKNOWN_ITEM;
                case WRONG_SLOT -> InventoryResult.Reason.WRONG_SLOT;
                case LEVEL_TOO_LOW -> InventoryResult.Reason.LEVEL_TOO_LOW;
                case CONDITIONS_NOT_MET -> InventoryResult.Reason.CONDITIONS_NOT_MET;
                case ALREADY_EQUIPPED -> InventoryResult.Reason.ALREADY_EQUIPPED;
            });
        };
    }

    @Override
    public InventoryResult destroyItem(CharacterId characterId, long itemId, int quantity) {
        if (presence.find(characterId).isEmpty()) {
            return new InventoryResult.Refused(InventoryResult.Reason.NOT_IN_GAME);
        }
        if (itemId <= 0) {
            return new InventoryResult.Refused(InventoryResult.Reason.UNKNOWN_ITEM);
        }
        Inventory inventory = inventories.of(characterId);
        Optional<List<InventoryChange>> changes = inventory.remove(new ItemId(itemId), quantity);
        if (changes.isEmpty()) {
            return new InventoryResult.Refused(InventoryResult.Reason.UNKNOWN_ITEM);
        }
        inventories.apply(characterId, inventory, changes.get());
        return new InventoryResult.Done();
    }

    @Override
    public InventoryResult useItem(CharacterId characterId, long itemId) {
        Optional<OnlinePlayer> player = presence.find(characterId);
        if (player.isEmpty()) {
            return new InventoryResult.Refused(InventoryResult.Reason.NOT_IN_GAME);
        }
        Inventory inventory = inventories.of(characterId);
        Optional<Item> item = itemId > 0 ? inventory.find(new ItemId(itemId)) : Optional.empty();
        if (item.isEmpty() || item.get().isEquipped()) {
            return new InventoryResult.Refused(InventoryResult.Reason.UNKNOWN_ITEM);
        }
        List<ItemEffect> healing = item.get().template().superType() == ItemSuperType.CONSUMABLE
                ? item.get().effects().stream().filter(effect -> effect.effectId() == RESTORE_LIFE_EFFECT).toList()
                : List.of();
        if (healing.isEmpty()) {
            return new InventoryResult.Refused(InventoryResult.Reason.NOT_USABLE);
        }
        if (!inventory.meetsConditions(item.get().template(), player.get().character().wearer())) {
            return new InventoryResult.Refused(InventoryResult.Reason.CONDITIONS_NOT_MET);
        }
        inventories.apply(characterId, inventory, inventory.remove(item.get().id(), 1).orElseThrow());
        int points = healing.stream().mapToInt(effect -> random.nextInt(effect.min(), effect.max() + 1)).sum();
        int restored = lives.heal(characterId, points);
        presence.find(characterId).ifPresent(online -> online.connection()
                .notify(new GameNotification.LifeRestored(restored)));
        inventories.showSheet(characterId);
        return new InventoryResult.Done();
    }
}
