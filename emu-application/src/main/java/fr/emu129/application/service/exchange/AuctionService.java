package fr.emu129.application.service.exchange;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

import fr.emu129.application.port.in.exchange.AuctionOpening;
import fr.emu129.application.port.in.exchange.AuctionUseCase;
import fr.emu129.application.port.out.AuctionEvent;
import fr.emu129.application.port.out.AuctionHouseRepository;
import fr.emu129.application.port.out.AuctionRepository;
import fr.emu129.application.port.out.ExchangeNotification;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.auction.AuctionHouse;
import fr.emu129.domain.auction.AuctionLine;
import fr.emu129.domain.auction.AuctionListing;
import fr.emu129.domain.auction.AuctionNotice;
import fr.emu129.domain.auction.LotSize;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.npc.Npc;

/**
 * Hôtels de vente. Une visite est un commerce comme un autre : elle partage le verrou et les règles d'exclusion
 * de {@link ExchangeService}, si bien qu'un même objet ne peut pas partir à deux endroits à la fois.
 */
public final class AuctionService implements AuctionUseCase {

    static final long MAX_PRICE = 1_000_000_000L;
    /** Ancienneté des ventes prises en compte dans le prix moyen. */
    static final Duration AVERAGE_PERIOD = Duration.ofDays(30);

    private final ExchangeService exchanges;
    private final PresenceRegistry presence;
    private final AuctionHouseRepository houses;
    private final AuctionRepository auctions;
    private final ItemTemplateRepository templates;
    private final Inventories inventories;
    private final Clock clock;
    /** Numéro de chaque ligne montrée aux joueurs, stable tant que le serveur tourne. */
    private final Map<LineKey, Integer> lineIds = new HashMap<>();
    private final Map<Integer, LineKey> linesById = new HashMap<>();

    public AuctionService(ExchangeService exchanges, PresenceRegistry presence, AuctionHouseRepository houses,
                          AuctionRepository auctions, ItemTemplateRepository templates, Inventories inventories,
                          Clock clock) {
        this.exchanges = Objects.requireNonNull(exchanges, "exchanges");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.houses = Objects.requireNonNull(houses, "houses");
        this.auctions = Objects.requireNonNull(auctions, "auctions");
        this.templates = Objects.requireNonNull(templates, "templates");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public AuctionOpening open(CharacterId characterId, int npcActorId, boolean selling) {
        synchronized (exchanges) {
            Optional<OnlinePlayer> player = presence.find(characterId).filter(found -> !found.fighting());
            if (player.isEmpty()) {
                return new AuctionOpening.Refused("not in game");
            }
            boolean switched = exchanges.activityOf(characterId, AuctionVisit.class).isPresent();
            if (!switched && exchanges.isBusy(characterId)) {
                return new AuctionOpening.Refused("already trading");
            }
            Optional<Npc> seller = exchanges.npcNear(player.get(), npcActorId);
            Optional<AuctionHouse> house = houses.findOnMap(player.get().mapId())
                    .filter(found -> seller.filter(npc -> npc.template().id() == found.npcTemplateId()).isPresent());
            if (house.isEmpty()) {
                return new AuctionOpening.Refused("NPC " + npcActorId + " keeps no auction house on map "
                        + player.get().mapId());
            }
            returnExpiredListings();
            exchanges.begin(characterId, new AuctionVisit(house.get(), selling));
            return new AuctionOpening.Opened(house.get(), switched, selling
                    ? auctions.findBySeller(house.get().mapId(), accountOf(player.get())) : List.of());
        }
    }

    // ------------------------------------------------------------------ vendre

    @Override
    public SaleOutcome sell(CharacterId characterId, long itemId, int lotRank, long price) {
        synchronized (exchanges) {
            Optional<AuctionVisit> visit = visitOf(characterId, AuctionVisit::selling);
            if (visit.isEmpty()) {
                return new SaleOutcome.Refused(SaleRefusal.NOT_SELLING);
            }
            return LotSize.ofRank(lotRank).map(lot -> sellIn(visit.get().house(), characterId, itemId, lot, price))
                    .orElseGet(() -> new SaleOutcome.Refused(SaleRefusal.INVALID));
        }
    }

    /** Aux mêmes conditions, sans la fenêtre du client : les bots n'en ont pas. */
    public SaleOutcome sellIn(AuctionHouse house, CharacterId characterId, long itemId, LotSize lot, long price) {
        synchronized (exchanges) {
            Inventory inventory = inventories.of(characterId);
            Optional<Item> item = inventories.findToHandOver(characterId, inventory, itemId);
            if (item.isEmpty() || price <= 0 || price > MAX_PRICE || item.get().quantity() < lot.quantity()) {
                return new SaleOutcome.Refused(SaleRefusal.INVALID);
            }
            ItemTemplate template = item.get().template();
            if (!house.acceptsType(template) || !house.acceptsLevel(template)) {
                return new SaleOutcome.Refused(SaleRefusal.NOT_ACCEPTED);
            }
            AccountId seller = accountOf(presence.find(characterId).orElseThrow());
            if (auctions.findBySeller(house.mapId(), seller).size() >= house.maxListings()) {
                return new SaleOutcome.Refused(SaleRefusal.TOO_MANY_LISTINGS);
            }
            long tax = house.taxOn(price);
            Kamas kamas = inventories.kamasOf(characterId).orElseThrow();
            if (kamas.amount() < tax) {
                return new SaleOutcome.Refused(SaleRefusal.TAX_TOO_HIGH);
            }
            AuctionListing[] listed = new AuctionListing[1];
            exchanges.atomically(List.of(characterId), () -> {
                inventories.setKamas(characterId, kamas.minus(tax));
                inventories.apply(characterId, inventory,
                        inventory.remove(item.get().id(), lot.quantity()).orElseThrow());
                listed[0] = auctions.add(new AuctionListing(0, house.mapId(), seller, template,
                        item.get().effects(), lot, price, clock.instant().plus(house.listingTime())));
            });
            showAppeared(listed[0]);
            return new SaleOutcome.Listed(listed[0]);
        }
    }

    @Override
    public WithdrawalOutcome withdraw(CharacterId characterId, long listingId) {
        synchronized (exchanges) {
            Optional<AuctionVisit> visit = visitOf(characterId, AuctionVisit::selling);
            if (visit.isEmpty()) {
                return WithdrawalOutcome.NOT_SELLING;
            }
            AccountId owner = accountOf(presence.find(characterId).orElseThrow());
            Optional<AuctionListing> listing = auctions.findById(listingId)
                    .filter(found -> found.seller().equals(owner)
                            && found.houseMapId() == visit.get().house().mapId());
            if (listing.isEmpty()) {
                return WithdrawalOutcome.UNKNOWN_LISTING;
            }
            takeBack(characterId, listing.get());
            return WithdrawalOutcome.WITHDRAWN;
        }
    }

    /** Le même retrait, sans la fenêtre du client : les bots n'en ont pas. */
    public WithdrawalOutcome withdrawListing(CharacterId characterId, long listingId) {
        synchronized (exchanges) {
            AccountId owner = accountOf(presence.find(characterId).orElseThrow());
            Optional<AuctionListing> listing = auctions.findById(listingId).filter(found -> found.seller().equals(owner));
            if (listing.isEmpty()) {
                return WithdrawalOutcome.UNKNOWN_LISTING;
            }
            takeBack(characterId, listing.get());
            return WithdrawalOutcome.WITHDRAWN;
        }
    }

    private void takeBack(CharacterId owner, AuctionListing listing) {
        exchanges.atomically(List.of(owner), () -> {
            auctions.delete(listing.id());
            receive(owner, listing);
        });
        showGone(listing);
    }

    // ------------------------------------------------------------------ acheter

    @Override
    public Optional<List<Integer>> browseType(CharacterId characterId, int itemTypeId) {
        synchronized (exchanges) {
            return visitOf(characterId, visit -> !visit.selling() && visit.house().itemTypes().contains(itemTypeId))
                    .map(visit -> {
                        visit.browseType(itemTypeId);
                        return auctions.findTemplatesOnSale(visit.house().mapId()).stream()
                                .filter(template -> template.typeId() == itemTypeId)
                                .map(ItemTemplate::id)
                                .toList();
                    });
        }
    }

    @Override
    public Optional<List<AuctionLine>> browseTemplate(CharacterId characterId, int templateId) {
        synchronized (exchanges) {
            return visitOf(characterId,
                    visit -> templates.findById(templateId).filter(visit.house()::acceptsType).isPresent())
                    .map(visit -> {
                        visit.browseTemplate(templateId);
                        return linesOf(visit.house().mapId(), templateId,
                                accountOf(presence.find(characterId).orElseThrow()));
                    });
        }
    }

    @Override
    public OptionalLong averagePrice(CharacterId characterId, int templateId) {
        synchronized (exchanges) {
            return visitOf(characterId, visit -> true)
                    .map(visit -> auctions.averageUnitPrice(visit.house().mapId(), templateId,
                            clock.instant().minus(AVERAGE_PERIOD)))
                    .orElse(OptionalLong.empty());
        }
    }

    @Override
    public PurchaseOutcome buy(CharacterId characterId, int lineId, int lotRank, long price) {
        synchronized (exchanges) {
            Optional<AuctionVisit> visit = visitOf(characterId, found -> !found.selling());
            if (visit.isEmpty()) {
                return PurchaseOutcome.NOT_BUYING;
            }
            LineKey line = linesById.get(lineId);
            Optional<LotSize> lot = LotSize.ofRank(lotRank);
            if (line == null || lot.isEmpty()) {
                return PurchaseOutcome.NO_LONGER_AVAILABLE;
            }
            // Du moins cher au plus cher : si le meilleur prix a changé, le joueur n'achète rien sans l'avoir vu.
            Optional<AuctionListing> cheapest = auctions
                    .findByTemplate(visit.get().house().mapId(), line.templateId()).stream()
                    .filter(listing -> listing.lot() == lot.get() && listing.effects().equals(line.effects())
                            && listing.expiresAt().isAfter(clock.instant()))
                    .findFirst()
                    .filter(listing -> listing.price() == price);
            if (cheapest.isEmpty()) {
                return PurchaseOutcome.NO_LONGER_AVAILABLE;
            }
            return buy(characterId, cheapest.get());
        }
    }

    /** Un lot précis, sans la fenêtre du client : les bots n'en ont pas. */
    public PurchaseOutcome buyListing(CharacterId characterId, long listingId) {
        synchronized (exchanges) {
            return auctions.findById(listingId).filter(listing -> listing.expiresAt().isAfter(clock.instant()))
                    .map(listing -> buy(characterId, listing)).orElse(PurchaseOutcome.NO_LONGER_AVAILABLE);
        }
    }

    private PurchaseOutcome buy(CharacterId characterId, AuctionListing bought) {
        synchronized (exchanges) {
            Kamas kamas = inventories.kamasOf(characterId).orElseThrow();
            if (kamas.amount() < bought.price()) {
                return PurchaseOutcome.NOT_ENOUGH_KAMAS;
            }
            exchanges.atomically(List.of(characterId), () -> {
                auctions.delete(bought.id());
                auctions.recordSale(bought, clock.instant());
                inventories.setKamas(characterId, kamas.minus(bought.price()));
                receive(characterId, bought);
                pay(bought.seller(), bought.price());
                leaveNotice(bought.seller(), AuctionNotice.sold(bought));
            });
            tellSeller(bought, AuctionNotice.sold(bought));
            showGone(bought);
            return PurchaseOutcome.BOUGHT;
        }
    }

    private void receive(CharacterId characterId, AuctionListing listing) {
        Inventory inventory = inventories.of(characterId);
        inventories.apply(characterId, inventory,
                inventory.add(listing.template(), listing.lot().quantity(), listing.effects()));
    }

    // ------------------------------------------------------------------ vendeur absent, lots expirés

    @Override
    public List<AuctionNotice> takeNotices(CharacterId characterId) {
        synchronized (exchanges) {
            return presence.find(characterId).map(player -> auctions.takeNotices(accountOf(player)))
                    .orElse(List.of());
        }
    }

    @Override
    public int returnExpiredListings() {
        synchronized (exchanges) {
            List<AuctionListing> expired = auctions.findExpired(clock.instant());
            for (AuctionListing listing : expired) {
                AuctionNotice notice = AuctionNotice.expired(listing);
                exchanges.atomically(List.of(), () -> {
                    auctions.delete(listing.id());
                    giveBack(listing);
                    leaveNotice(listing.seller(), notice);
                });
                tellSeller(listing, notice);
                showGone(listing);
            }
            return expired.size();
        }
    }

    private void pay(AccountId seller, long price) {
        CharacterId bot = new CharacterId(seller.value());
        if (bot.isBot()) {
            inventories.giveKamas(bot, price);
        } else {
            exchanges.creditBank(seller, price);
        }
    }

    /** Un bot n'a pas de compte, donc pas de banque : tout lui revient dans son sac. */
    private void giveBack(AuctionListing listing) {
        CharacterId bot = new CharacterId(listing.seller().value());
        if (!bot.isBot()) {
            exchanges.storeInBank(listing.seller(), listing.template(), listing.lot().quantity(), listing.effects());
        } else if (inventories.kamasOf(bot).isPresent()) {
            inventories.give(bot, listing.template(), listing.lot().quantity(), listing.effects());
        }
    }

    /** Un vendeur hors jeu l'apprendra à sa prochaine connexion. */
    private void leaveNotice(AccountId seller, AuctionNotice notice) {
        if (!new CharacterId(seller.value()).isBot() && playersOf(seller).isEmpty()) {
            auctions.addNotice(seller, notice);
        }
    }

    private void tellSeller(AuctionListing listing, AuctionNotice notice) {
        for (OnlinePlayer seller : playersOf(listing.seller())) {
            send(seller, new AuctionEvent.ListingEnded(notice));
            exchanges.activityOf(seller.character().id(), AuctionVisit.class)
                    .filter(visit -> visit.selling() && visit.house().mapId() == listing.houseMapId())
                    .ifPresent(visit -> send(seller, new AuctionEvent.ListingRemoved(listing.id())));
        }
    }

    private List<OnlinePlayer> playersOf(AccountId account) {
        return presence.all().stream().filter(player -> accountOf(player).equals(account)).toList();
    }

    // ------------------------------------------------------------------ ce que voient les acheteurs

    private void showAppeared(AuctionListing listing) {
        boolean first = auctions.findByTemplate(listing.houseMapId(), listing.template().id()).size() == 1;
        if (first) {
            tellBuyers(listing.houseMapId(), visit -> visit.showsType(listing.template().typeId()),
                    new AuctionEvent.TemplateAppeared(listing.template().id()));
        }
        showLine(listing);
    }

    private void showGone(AuctionListing listing) {
        showLine(listing);
        if (auctions.findByTemplate(listing.houseMapId(), listing.template().id()).isEmpty()) {
            tellBuyers(listing.houseMapId(), visit -> visit.showsType(listing.template().typeId()),
                    new AuctionEvent.TemplateDisappeared(listing.template().id()));
        }
    }

    /** Montre la ligne de ce lot dans son nouvel état à ceux qui regardent son modèle, vendeurs compris. */
    private void showLine(AuctionListing listing) {
        int templateId = listing.template().id();
        int lineId = lineIdOf(new LineKey(templateId, listing.effects()));
        tellVisitors(listing.houseMapId(), visit -> visit.showsTemplate(templateId),
                viewer -> linesOf(listing.houseMapId(), templateId, accountOf(viewer)).stream()
                        .filter(line -> line.id() == lineId)
                        .findFirst()
                        .<AuctionEvent>map(AuctionEvent.LineChanged::new)
                        .orElseGet(() -> new AuctionEvent.LineRemoved(lineId)));
    }

    private void tellBuyers(int houseMapId, Predicate<AuctionVisit> interested, AuctionEvent event) {
        tellVisitors(houseMapId, visit -> !visit.selling() && interested.test(visit), viewer -> event);
    }

    private void tellVisitors(int houseMapId, Predicate<AuctionVisit> interested,
                              Function<OnlinePlayer, AuctionEvent> eventFor) {
        exchanges.occupiedWith(AuctionVisit.class).forEach((characterId, visit) -> {
            if (visit.house().mapId() == houseMapId && interested.test(visit)) {
                presence.find(characterId).ifPresent(player -> send(player, eventFor.apply(player)));
            }
        });
    }

    private static void send(OnlinePlayer player, AuctionEvent event) {
        player.connection().notify(new ExchangeNotification.AuctionChanged(event));
    }

    /** Regroupe les lots d'un modèle par exemplaires identiques, avec le meilleur prix de chaque taille. */
    private List<AuctionLine> linesOf(int houseMapId, int templateId, AccountId viewer) {
        Map<LineKey, List<AuctionListing>> groups = new LinkedHashMap<>();
        for (AuctionListing listing : auctions.findByTemplate(houseMapId, templateId)) {
            groups.computeIfAbsent(new LineKey(templateId, listing.effects()), key -> new ArrayList<>()).add(listing);
        }
        List<AuctionLine> lines = new ArrayList<>(groups.size());
        groups.forEach((key, listings) -> {
            Map<LotSize, Long> prices = new EnumMap<>(LotSize.class);
            listings.forEach(listing -> prices.merge(listing.lot(), listing.price(), Math::min));
            Set<LotSize> ownLots = EnumSet.noneOf(LotSize.class);
            listings.stream()
                    .filter(listing -> listing.seller().equals(viewer) && listing.price() == prices.get(listing.lot()))
                    .forEach(listing -> ownLots.add(listing.lot()));
            lines.add(new AuctionLine(lineIdOf(key), listings.getFirst().template(), key.effects(), prices, ownLots));
        });
        return lines;
    }

    private int lineIdOf(LineKey key) {
        return lineIds.computeIfAbsent(key, added -> {
            int id = lineIds.size() + 1;
            linesById.put(id, added);
            return id;
        });
    }

    /** La visite en cours, si elle convient et si le joueur est toujours sur la carte de l'hôtel. */
    private Optional<AuctionVisit> visitOf(CharacterId characterId, Predicate<AuctionVisit> expected) {
        return exchanges.activityOf(characterId, AuctionVisit.class)
                .filter(expected)
                .filter(visit -> presence.find(characterId)
                        .filter(player -> player.mapId() == visit.house().mapId())
                        .isPresent());
    }

    private static AccountId accountOf(OnlinePlayer player) {
        return player.character().accountId();
    }

    /** Ce qui rend deux lots interchangeables aux yeux d'un acheteur. */
    private record LineKey(int templateId, List<ItemEffect> effects) {
    }
}
