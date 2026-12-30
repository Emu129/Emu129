package fr.emu129.application.service.exchange;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.random.RandomGenerator;

import fr.emu129.application.port.in.exchange.MerchantUseCase;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.ExchangeNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.MerchantRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.guild.GuildIdentity;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.merchant.MerchantStand;
import fr.emu129.domain.merchant.Shop;
import fr.emu129.domain.merchant.ShopItem;
import fr.emu129.domain.scene.MapActor;
import fr.emu129.domain.world.Appearance;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;

/**
 * Mode marchand. Comme les hôtels de vente, il partage le verrou et les règles d'exclusion de
 * {@link ExchangeService} : un même objet ne peut pas partir à deux endroits à la fois.
 */
public final class MerchantService implements MerchantUseCase {

    /** Orientations où l'on voit le marchand de face. */
    private static final List<Orientation> FACING = List.of(Orientation.SOUTH_EAST, Orientation.SOUTH_WEST);

    private final ExchangeService exchanges;
    private final PresenceRegistry presence;
    private final MerchantRepository merchants;
    private final CharacterRepository characters;
    private final Inventories inventories;
    private final MapRepository maps;
    private final MapPopulations populations;
    private final RandomGenerator random;
    private volatile Function<CharacterId, Optional<GuildIdentity>> guildOf = owner -> Optional.empty();
    private volatile Predicate<CharacterId> showcase = owner -> false;

    public MerchantService(ExchangeService exchanges, PresenceRegistry presence, MerchantRepository merchants,
                           CharacterRepository characters, Inventories inventories, MapRepository maps,
                           MapPopulations populations, RandomGenerator random) {
        this.exchanges = Objects.requireNonNull(exchanges, "exchanges");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.merchants = Objects.requireNonNull(merchants, "merchants");
        this.characters = Objects.requireNonNull(characters, "characters");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.populations = Objects.requireNonNull(populations, "populations");
        this.random = Objects.requireNonNull(random, "random");
    }

    /** @param guilds la guilde d'un personnage, dont l'étal porte le blason */
    public void showGuildsWith(Function<CharacterId, Optional<GuildIdentity>> guilds) {
        this.guildOf = Objects.requireNonNull(guilds, "guilds");
    }

    /** @param showcase les marchands dont on regarde l'étal sans rien pouvoir y acheter */
    public void showcaseWith(Predicate<CharacterId> showcase) {
        this.showcase = Objects.requireNonNull(showcase, "showcase");
    }

    // ------------------------------------------------------------------ son magasin

    @Override
    public Optional<Shop> organize(CharacterId characterId) {
        synchronized (exchanges) {
            if (freePlayer(characterId).isEmpty()) {
                return Optional.empty();
            }
            exchanges.begin(characterId, new ShopKeeping());
            return Optional.of(merchants.shopOf(characterId));
        }
    }

    @Override
    public OfferOutcome offer(CharacterId characterId, long itemId, int quantity, long unitPrice) {
        synchronized (exchanges) {
            if (!isOrganizing(characterId) || itemId <= 0 || quantity < 0 || unitPrice <= 0
                    || unitPrice > ShopItem.MAX_UNIT_PRICE) {
                return new OfferOutcome.Refused();
            }
            Shop shop = merchants.shopOf(characterId);
            return quantity == 0 ? changePrice(shop, new ItemId(itemId), unitPrice)
                    : addToShop(characterId, shop, new ItemId(itemId), quantity, unitPrice);
        }
    }

    private OfferOutcome changePrice(Shop shop, ItemId id, long unitPrice) {
        return shop.find(id)
                .<OfferOutcome>map(found -> {
                    merchants.update(id, found.item().quantity(), unitPrice);
                    return new OfferOutcome.Placed(new ShopItem(found.item(), unitPrice));
                })
                .orElseGet(OfferOutcome.Refused::new);
    }

    /** Des exemplaires identiques à ceux du magasin les rejoignent, et tous prennent le nouveau prix. */
    private OfferOutcome addToShop(CharacterId characterId, Shop shop, ItemId id, int quantity, long unitPrice) {
        Inventory inventory = inventories.of(characterId);
        Optional<Item> item = inventories.findToHandOver(characterId, inventory, id.value())
                .filter(found -> found.quantity() >= quantity);
        if (item.isEmpty()) {
            return new OfferOutcome.Refused();
        }
        Optional<ShopItem> stack = shop.stackFor(item.get().template(), item.get().effects());
        if (stack.isEmpty() && shop.items().size() >= Shop.MAX_ITEMS) {
            return new OfferOutcome.Full();
        }
        ShopItem[] placed = new ShopItem[1];
        exchanges.atomically(List.of(characterId), () -> {
            inventories.apply(characterId, inventory, inventory.remove(id, quantity).orElseThrow());
            if (stack.isPresent()) {
                placed[0] = new ShopItem(withQuantity(stack.get().item(), stack.get().item().quantity() + quantity),
                        unitPrice);
                merchants.update(placed[0].item().id(), placed[0].item().quantity(), unitPrice);
            } else {
                placed[0] = merchants.add(characterId, new ItemDraft(item.get().template(), quantity,
                        Optional.empty(), item.get().effects()), unitPrice);
            }
        });
        return new OfferOutcome.Placed(placed[0]);
    }

    @Override
    public WithdrawalOutcome withdraw(CharacterId characterId, long itemId, int quantity) {
        synchronized (exchanges) {
            if (!isOrganizing(characterId)) {
                return new WithdrawalOutcome.NotOrganizing();
            }
            Optional<ShopItem> found = itemId <= 0 || quantity <= 0 ? Optional.empty()
                    : merchants.shopOf(characterId).find(new ItemId(itemId));
            if (found.isEmpty()) {
                return new WithdrawalOutcome.UnknownItem();
            }
            int moved = Math.min(quantity, found.get().item().quantity());
            exchanges.atomically(List.of(characterId), () -> {
                take(found.get(), moved);
                receive(characterId, found.get(), moved);
            });
            int left = found.get().item().quantity() - moved;
            return new WithdrawalOutcome.Withdrawn(left == 0 ? Optional.empty()
                    : Optional.of(new ShopItem(withQuantity(found.get().item(), left), found.get().unitPrice())));
        }
    }

    private void take(ShopItem from, int quantity) {
        int left = from.item().quantity() - quantity;
        if (left == 0) {
            merchants.remove(from.item().id());
        } else {
            merchants.update(from.item().id(), left, from.unitPrice());
        }
    }

    private void receive(CharacterId characterId, ShopItem bought, int quantity) {
        Inventory inventory = inventories.of(characterId);
        inventories.apply(characterId, inventory,
                inventory.add(bought.item().template(), quantity, bought.item().effects()));
    }

    private static Item withQuantity(Item item, int quantity) {
        return new Item(item.id(), item.template(), quantity, Optional.empty(), item.effects());
    }

    private boolean isOrganizing(CharacterId characterId) {
        return exchanges.activityOf(characterId, ShopKeeping.class).isPresent()
                && presence.find(characterId).isPresent();
    }

    // ------------------------------------------------------------------ devenir marchand et revenir

    @Override
    public StandOutcome quote(CharacterId characterId) {
        synchronized (exchanges) {
            Optional<OnlinePlayer> player = isOrganizing(characterId) ? presence.find(characterId)
                    : freePlayer(characterId);
            if (player.isEmpty() || player.get().movement().isPresent()) {
                return new StandOutcome.Refused(StandRefusal.BUSY);
            }
            Shop shop = merchants.shopOf(characterId);
            if (shop.items().isEmpty()) {
                return new StandOutcome.Refused(StandRefusal.NOTHING_TO_SELL);
            }
            List<MerchantStand> stands = rivalsOf(player.get());
            if (stands.size() >= MerchantStand.MAX_PER_MAP) {
                return new StandOutcome.Refused(StandRefusal.MAP_FULL);
            }
            if (isTaken(player.get(), stands)) {
                return new StandOutcome.Refused(StandRefusal.CELL_TAKEN);
            }
            return new StandOutcome.Accepted(shop.value(), shop.tax());
        }
    }

    /** Les étals dont il doit tenir compte : pour un vrai joueur, ceux des bots lui laissent la place. */
    private List<MerchantStand> rivalsOf(OnlinePlayer player) {
        return merchants.standsOn(player.mapId()).stream()
                .filter(stand -> player.character().id().isBot() || !stand.owner().isBot()).toList();
    }

    /** Un bot s'en va s'il est sur cette cellule, ou s'il occupe la dernière place de la carte. */
    private void makeRoomFor(OnlinePlayer player) {
        List<MerchantStand> stands = merchants.standsOn(player.mapId());
        List<MerchantStand> bots = stands.stream().filter(stand -> stand.owner().isBot()).toList();
        Optional<MerchantStand> leaving = bots.stream().filter(stand -> stand.position().cellId() == player.cellId())
                .findFirst().or(() -> stands.size() < MerchantStand.MAX_PER_MAP ? Optional.empty()
                        : bots.stream().findFirst());
        leaving.ifPresent(stand -> closeStand(stand.owner()));
    }

    /** Un autre marchand, un PNJ ou un autre joueur est déjà sur la cellule du joueur. */
    private boolean isTaken(OnlinePlayer player, List<MerchantStand> stands) {
        int cell = player.cellId();
        return stands.stream().anyMatch(stand -> stand.position().cellId() == cell)
                || presence.playersOn(player.mapId()).stream().anyMatch(other -> other.cellId() == cell
                        && !other.character().id().equals(player.character().id()))
                || maps.findById(player.mapId()).map(populations::of).stream()
                        .flatMap(population -> population.npcs().stream()).anyMatch(npc -> npc.cellId() == cell);
    }

    @Override
    public StandOutcome openStand(CharacterId characterId) {
        synchronized (exchanges) {
            StandOutcome outcome = quote(characterId);
            if (!(outcome instanceof StandOutcome.Accepted accepted)) {
                return outcome;
            }
            Kamas kamas = inventories.kamasOf(characterId).orElseThrow();
            if (kamas.amount() < accepted.tax()) {
                return new StandOutcome.Refused(StandRefusal.TAX_TOO_HIGH);
            }
            OnlinePlayer player = presence.find(characterId).orElseThrow();
            if (!characterId.isBot()) {
                makeRoomFor(player);
            }
            exchanges.atomically(List.of(characterId), () -> {
                inventories.setKamas(characterId, kamas.minus(accepted.tax()));
                merchants.openStand(new MerchantStand(characterId,
                        new MapPosition(player.mapId(), player.cellId()),
                        FACING.get(random.nextInt(FACING.size()))));
            });
            return accepted;
        }
    }

    @Override
    public void showStand(CharacterId ownerId) {
        synchronized (exchanges) {
            merchants.standOf(ownerId).ifPresent(stand -> toActor(stand).ifPresent(actor ->
                    tellMap(stand.position().mapId(), new MapNotification.MerchantAppeared(actor))));
        }
    }

    @Override
    public void closeStand(CharacterId ownerId) {
        synchronized (exchanges) {
            merchants.standOf(ownerId).ifPresent(stand -> {
                merchants.closeStand(ownerId);
                exchanges.occupiedWith(MerchantVisit.class).forEach((visitor, visit) -> {
                    if (visit.merchantId().equals(ownerId)) {
                        exchanges.leave(visitor);
                    }
                });
                tellMap(stand.position().mapId(), new MapNotification.PlayerDisappeared(ownerId));
            });
        }
    }

    @Override
    public void collectEarnings(CharacterId ownerId) {
        synchronized (exchanges) {
            if (presence.find(ownerId).isEmpty()) {
                return;
            }
            exchanges.atomically(List.of(ownerId), () -> {
                long earned = merchants.takeEarnings(ownerId);
                if (earned > 0) {
                    inventories.giveKamas(ownerId, earned);
                }
            });
        }
    }

    // ------------------------------------------------------------------ acheter

    @Override
    public List<MapActor> merchantsAround(CharacterId characterId) {
        return presence.find(characterId)
                .map(player -> merchants.standsOn(player.mapId()).stream()
                        .flatMap(stand -> toActor(stand).stream()).toList())
                .orElse(List.of());
    }

    @Override
    public Optional<Shop> visit(CharacterId characterId, long merchantId) {
        synchronized (exchanges) {
            Optional<OnlinePlayer> player = freePlayer(characterId);
            if (player.isEmpty() || merchantId <= 0) {
                return Optional.empty();
            }
            CharacterId merchant = new CharacterId(merchantId);
            if (!isStandingOn(merchant, player.get().mapId())) {
                return Optional.empty();
            }
            exchanges.begin(characterId, new MerchantVisit(merchant));
            return Optional.of(merchants.shopOf(merchant));
        }
    }

    @Override
    public boolean buy(CharacterId characterId, long itemId, int quantity) {
        synchronized (exchanges) {
            Optional<MerchantVisit> visit = exchanges.activityOf(characterId, MerchantVisit.class);
            Optional<OnlinePlayer> player = presence.find(characterId);
            if (visit.isEmpty() || player.isEmpty() || itemId <= 0 || quantity <= 0
                    || showcase.test(visit.get().merchantId())
                    || !isStandingOn(visit.get().merchantId(), player.get().mapId())) {
                return false;
            }
            CharacterId merchant = visit.get().merchantId();
            Optional<ShopItem> item = merchants.shopOf(merchant).find(new ItemId(itemId))
                    .filter(found -> found.item().quantity() >= quantity);
            Kamas kamas = inventories.kamasOf(characterId).orElseThrow();
            if (item.isEmpty() || kamas.amount() < item.get().priceOf(quantity)) {
                return false;
            }
            long price = item.get().priceOf(quantity);
            exchanges.atomically(List.of(characterId), () -> {
                take(item.get(), quantity);
                merchants.addEarnings(merchant, price);
                inventories.setKamas(characterId, kamas.minus(price));
                receive(characterId, item.get(), quantity);
            });
            Shop left = merchants.shopOf(merchant);
            tellVisitors(merchant, new ExchangeNotification.MerchantShopChanged(left));
            if (left.items().isEmpty()) {
                closeStand(merchant);
            }
            return true;
        }
    }

    @Override
    public boolean isVisiting(CharacterId characterId) {
        synchronized (exchanges) {
            return exchanges.activityOf(characterId, MerchantVisit.class).isPresent();
        }
    }

    private boolean isStandingOn(CharacterId merchant, int mapId) {
        return merchants.standOf(merchant).filter(stand -> stand.position().mapId() == mapId).isPresent();
    }

    private Optional<OnlinePlayer> freePlayer(CharacterId characterId) {
        return exchanges.isBusy(characterId) ? Optional.empty()
                : presence.find(characterId).filter(player -> !player.fighting());
    }

    private void tellVisitors(CharacterId merchant, GameNotification notification) {
        exchanges.occupiedWith(MerchantVisit.class).forEach((visitor, visit) -> {
            if (visit.merchantId().equals(merchant)) {
                presence.find(visitor).ifPresent(player -> player.connection().notify(notification));
            }
        });
    }

    private void tellMap(int mapId, GameNotification notification) {
        presence.playersOn(mapId).forEach(player -> player.connection().notify(notification));
    }

    private Optional<MapActor> toActor(MerchantStand stand) {
        return characters.findById(stand.owner()).map(owner -> new MapActor(owner.movedTo(stand.position()),
                stand.orientation(), inventories.of(stand.owner()).accessories(), Optional.empty(), Appearance.NORMAL,
                Optional.empty(), guildOf.apply(stand.owner())));
    }
}
