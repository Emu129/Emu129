package fr.emu129.application.service.exchange;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import fr.emu129.application.port.in.exchange.MountBagUseCase;
import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.ExchangeNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MountBagRepository;
import fr.emu129.application.port.out.MountNotice;
import fr.emu129.application.port.out.MountRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.InventoryChange;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.mount.Mount;
import fr.emu129.domain.mount.MountBag;
import fr.emu129.domain.mount.MountId;

/**
 * Objets confiés à la dragodinde équipée. Comme les hôtels de vente et les marchands, il partage le verrou et les
 * règles d'exclusion de {@link ExchangeService} : un même objet ne peut pas partir à deux endroits à la fois.
 */
public final class MountBagService implements MountBagUseCase {

    private final ExchangeService exchanges;
    private final PresenceRegistry presence;
    private final MountRepository mounts;
    private final MountBagRepository bags;
    private final Inventories inventories;

    public MountBagService(ExchangeService exchanges, PresenceRegistry presence, MountRepository mounts,
                           MountBagRepository bags, Inventories inventories) {
        this.exchanges = Objects.requireNonNull(exchanges, "exchanges");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.mounts = Objects.requireNonNull(mounts, "mounts");
        this.bags = Objects.requireNonNull(bags, "bags");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
    }

    @Override
    public Optional<MountBag> open(CharacterId characterId) {
        synchronized (exchanges) {
            Optional<Mount> mount = mounts.findEquipped(characterId);
            if (mount.isEmpty() || exchanges.isBusy(characterId)
                    || presence.find(characterId).filter(player -> !player.fighting()).isEmpty()) {
                return Optional.empty();
            }
            exchanges.begin(characterId, new MountLoading());
            return mount.map(this::bagOf);
        }
    }

    @Override
    public boolean isOpen(CharacterId characterId) {
        synchronized (exchanges) {
            return exchanges.activityOf(characterId, MountLoading.class).isPresent();
        }
    }

    @Override
    public void deposit(CharacterId characterId, long itemId, int quantity) {
        synchronized (exchanges) {
            openedMount(characterId).ifPresent(mount -> exchanges.atomically(List.of(characterId),
                    () -> load(characterId, mount, itemId, quantity)));
        }
    }

    @Override
    public void depositAll(CharacterId characterId, boolean onlyStored, Set<Long> itemIds) {
        synchronized (exchanges) {
            openedMount(characterId).ifPresent(mount -> {
                Set<Integer> stored = bags.load(mount.id()).items().stream()
                        .map(item -> item.template().id()).collect(Collectors.toSet());
                List<Item> moved = inventories.of(characterId).items().stream()
                        .filter(item -> item.canLeaveBag() && itemIds.contains(item.id().value()))
                        .filter(item -> !onlyStored || stored.contains(item.template().id()))
                        .toList();
                exchanges.atomically(List.of(characterId), () -> {
                    for (Item item : moved) {
                        if (!load(characterId, mount, item.id().value(), item.quantity())) {
                            return;
                        }
                    }
                });
            });
        }
    }

    /** Faux, et le joueur est prévenu, si elle ne peut plus porter un seul exemplaire de l'objet. */
    private boolean load(CharacterId characterId, Mount mount, long itemId, int quantity) {
        Inventory inventory = inventories.of(characterId);
        Optional<Item> item = inventories.findToHandOver(characterId, inventory, itemId);
        if (item.isEmpty() || quantity <= 0) {
            return true;
        }
        MountBag bag = bagOf(mount);
        int moved = Math.min(Math.min(quantity, item.get().quantity()),
                bag.roomFor(item.get().template().weight()));
        if (moved == 0) {
            notify(characterId, new CharacterNotification.MountChanged(new MountNotice.BagFull()));
            return false;
        }
        inventories.apply(characterId, inventory, inventory.remove(item.get().id(), moved).orElseThrow());
        applyToBag(characterId, mount, bag.items(),
                bag.items().add(item.get().template(), moved, item.get().effects()));
        return true;
    }

    @Override
    public void withdraw(CharacterId characterId, long itemId, int quantity) {
        synchronized (exchanges) {
            openedMount(characterId).ifPresent(mount -> {
                Inventory carried = bags.load(mount.id());
                Optional<Item> item = itemId <= 0 || quantity <= 0 ? Optional.empty()
                        : carried.find(new ItemId(itemId));
                item.ifPresent(found -> exchanges.atomically(List.of(characterId), () -> {
                    int moved = Math.min(quantity, found.quantity());
                    applyToBag(characterId, mount, carried, carried.remove(found.id(), moved).orElseThrow());
                    Inventory inventory = inventories.of(characterId);
                    inventories.apply(characterId, inventory,
                            inventory.add(found.template(), moved, found.effects()));
                }));
            });
        }
    }

    private Optional<Mount> openedMount(CharacterId characterId) {
        return isOpen(characterId) ? mounts.findEquipped(characterId) : Optional.empty();
    }

    private MountBag bagOf(Mount mount) {
        return new MountBag(bags.load(mount.id()), mount.maxPods());
    }

    /** Sauvegarde les changements et montre chaque objet dans son nouvel état, puis la charge de la dragodinde. */
    private void applyToBag(CharacterId characterId, Mount mount, Inventory before, List<InventoryChange> changes) {
        changes.forEach(change -> notify(characterId, save(mount.id(), before, change)));
        MountBag after = bagOf(mount);
        notify(characterId, new CharacterNotification.MountChanged(
                new MountNotice.LoadChanged(after.usedPods(), after.maxPods())));
    }

    private GameNotification save(MountId mountId, Inventory before, InventoryChange change) {
        return switch (change) {
            case InventoryChange.Created created ->
                    new ExchangeNotification.BankItemChanged(bags.add(mountId, created.draft()));
            case InventoryChange.QuantityChanged changed -> {
                bags.updateQuantity(changed.itemId(), changed.quantity());
                Item stack = before.find(changed.itemId()).orElseThrow();
                yield new ExchangeNotification.BankItemChanged(new Item(stack.id(), stack.template(),
                        changed.quantity(), Optional.empty(), stack.effects()));
            }
            case InventoryChange.Deleted deleted -> {
                bags.delete(deleted.itemId());
                yield new ExchangeNotification.BankItemRemoved(deleted.itemId());
            }
            case InventoryChange.Moved moved -> throw new IllegalStateException("A mount wears nothing");
            case InventoryChange.EffectsChanged changed ->
                    throw new IllegalStateException("Items do not change on a mount");
        };
    }

    private void notify(CharacterId characterId, GameNotification notification) {
        presence.find(characterId).ifPresent(player -> player.connection().notify(notification));
    }
}
