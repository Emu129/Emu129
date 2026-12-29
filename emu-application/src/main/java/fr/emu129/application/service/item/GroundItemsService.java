package fr.emu129.application.service.item;

import java.time.Duration;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

import fr.emu129.application.port.in.item.DropItemsUseCase;
import fr.emu129.application.port.in.item.InventoryResult;
import fr.emu129.application.port.out.FightScheduler;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.HouseRepository;
import fr.emu129.application.port.out.LaidObjectRepository;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.port.out.TeleporterRepository;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.GroundItem;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.LivingItem;
import fr.emu129.domain.mount.LaidObject;
import fr.emu129.domain.world.MapCell;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.MapPosition;

/**
 * Les objets posés au sol. Le client prévient qu'ils « disparaissent au bout de quelques minutes (ou quelques heures
 * dans votre maison) » : ils ne vivent donc qu'en mémoire, et un redémarrage du serveur les fait disparaître aussi.
 *
 * <p>Chaque pile n'est rendue qu'une fois : la poser, la ramasser et la faire disparaître se font sous le même verrou.
 */
public final class GroundItemsService implements DropItemsUseCase {

    static final Duration LIFETIME = Duration.ofMinutes(10);
    static final Duration LIFETIME_IN_HOUSE = Duration.ofHours(3);

    private final PresenceRegistry presence;
    private final Inventories inventories;
    private final MapRepository maps;
    private final TeleporterRepository teleporters;
    private final LaidObjectRepository laidObjects;
    private final HouseRepository houses;
    private final FightScheduler scheduler;
    /** Par carte, puis par cellule. */
    private final Map<Integer, Map<Integer, GroundItem>> ground = new HashMap<>();

    /** @param laidObjects objets d'élevage, dont les cellules sont déjà prises */
    public GroundItemsService(PresenceRegistry presence, Inventories inventories, MapRepository maps,
                              TeleporterRepository teleporters, LaidObjectRepository laidObjects,
                              HouseRepository houses, FightScheduler scheduler) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.teleporters = Objects.requireNonNull(teleporters, "teleporters");
        this.laidObjects = Objects.requireNonNull(laidObjects, "laidObjects");
        this.houses = Objects.requireNonNull(houses, "houses");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @Override
    public synchronized InventoryResult drop(CharacterId characterId, long itemId, int quantity) {
        Optional<OnlinePlayer> found = present(characterId);
        if (found.isEmpty()) {
            return refused(InventoryResult.Reason.NOT_IN_GAME);
        }
        OnlinePlayer player = found.get();
        Inventory inventory = inventories.of(characterId);
        Optional<Item> carried = itemId <= 0 || quantity <= 0 ? Optional.empty()
                : inventory.find(new ItemId(itemId)).filter(item -> !item.isEquipped());
        if (carried.isEmpty()) {
            return refused(InventoryResult.Reason.UNKNOWN_ITEM);
        }
        Item item = carried.get();
        if (item.isFavorite()) {
            return refused(InventoryResult.Reason.FAVORITE_ITEM);
        }
        if (!canLieOnGround(item)) {
            return refused(InventoryResult.Reason.NOT_DROPPABLE);
        }
        Optional<Integer> cell = freeCellNear(player);
        if (cell.isEmpty()) {
            return refused(InventoryResult.Reason.NO_ROOM_ON_GROUND);
        }
        GroundItem dropped = new GroundItem(cell.get(), item.template(), Math.min(quantity, item.quantity()),
                item.effects());
        inventories.apply(characterId, inventory, inventory.remove(item.id(), quantity).orElseThrow());
        int mapId = player.mapId();
        ground.computeIfAbsent(mapId, id -> new TreeMap<>()).put(dropped.cellId(), dropped);
        tellMap(mapId, new MapNotification.GroundItemsShown(List.of(dropped)));
        scheduler.schedule(houses.findByRoom(mapId).isPresent() ? LIFETIME_IN_HOUSE : LIFETIME,
                () -> expire(mapId, dropped));
        return new InventoryResult.Done();
    }

    @Override
    public synchronized InventoryResult pickUp(CharacterId characterId) {
        Optional<OnlinePlayer> player = present(characterId);
        Optional<GroundItem> lying = player.flatMap(found -> Optional.ofNullable(
                ground.getOrDefault(found.mapId(), Map.of()).get(found.cellId())));
        if (lying.isEmpty()) {
            return new InventoryResult.Done();
        }
        GroundItem item = lying.get();
        Inventory inventory = inventories.of(characterId);
        int maxPods = inventories.sheetOf(player.get().character(), inventory).characteristics().maxPods();
        if (inventory.usedPods() + item.weight() > maxPods) {
            return refused(InventoryResult.Reason.INVENTORY_FULL);
        }
        remove(player.get().mapId(), item);
        inventories.give(characterId, item.template(), item.quantity(), item.effects());
        return new InventoryResult.Done();
    }

    @Override
    public synchronized List<GroundItem> itemsAround(CharacterId characterId) {
        return presence.find(characterId)
                .map(player -> List.copyOf(ground.getOrDefault(player.mapId(), Map.of()).values()))
                .orElse(List.of());
    }

    /** Le modèle de l'objet posé à cet endroit. */
    public synchronized OptionalInt itemAt(MapPosition position) {
        GroundItem lying = ground.getOrDefault(position.mapId(), Map.of()).get(position.cellId());
        return lying == null ? OptionalInt.empty() : OptionalInt.of(lying.template().id());
    }

    /** Disparaît, sauf si quelqu'un l'a ramassé ; un autre objet a pu être posé là depuis. */
    private synchronized void expire(int mapId, GroundItem item) {
        if (ground.getOrDefault(mapId, Map.of()).get(item.cellId()) == item) {
            remove(mapId, item);
        }
    }

    private void remove(int mapId, GroundItem item) {
        ground.computeIfPresent(mapId, (id, cells) -> {
            cells.remove(item.cellId());
            return cells.isEmpty() ? null : cells;
        });
        tellMap(mapId, new MapNotification.GroundItemGone(item.cellId()));
    }

    /** En jeu, vivant et hors combat. */
    private Optional<OnlinePlayer> present(CharacterId characterId) {
        return presence.find(characterId)
                .filter(player -> !player.fighting() && player.character().energy().isAlive());
    }

    /** Un objet lié à son propriétaire ou un objet de quête ne se pose pas. */
    private static boolean canLieOnGround(Item item) {
        return item.template().superType() != ItemSuperType.QUEST && !item.isBound() && item.effects().stream()
                .noneMatch(effect -> effect.effectId() == LivingItem.NOT_EXCHANGEABLE_EFFECT);
    }

    /** La cellule libre la plus proche, parmi celles qui touchent le personnage. */
    private Optional<Integer> freeCellNear(OnlinePlayer player) {
        int mapId = player.mapId();
        Optional<MapLayout> layout = maps.findById(mapId).map(MapLayout::of);
        if (layout.isEmpty()) {
            return Optional.empty();
        }
        Set<Integer> taken = presence.playersOn(mapId).stream().map(OnlinePlayer::cellId).collect(Collectors.toSet());
        taken.addAll(ground.getOrDefault(mapId, Map.of()).keySet());
        laidObjects.findIn(mapId).stream().map(LaidObject::cellId).forEach(taken::add);
        return layout.get().cells().stream()
                .filter(cell -> cell.holdsMonsters() && !cell.hasInteractiveObject() && !taken.contains(cell.id())
                        && layout.get().areNeighbours(player.cellId(), cell.id())
                        && teleporters.findAt(new MapPosition(mapId, cell.id())).isEmpty())
                .map(MapCell::id)
                .min(Comparator.comparingDouble(cellId -> layout.get().distance(player.cellId(), cellId)));
    }

    private void tellMap(int mapId, GameNotification notification) {
        presence.playersOn(mapId).forEach(player -> player.connection().notify(notification));
    }

    private static InventoryResult refused(InventoryResult.Reason reason) {
        return new InventoryResult.Refused(reason);
    }
}
