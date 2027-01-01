package fr.emu129.application.service.bot;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import fr.emu129.application.port.in.exchange.AuctionUseCase.PurchaseOutcome;
import fr.emu129.application.port.in.exchange.AuctionUseCase.SaleOutcome;
import fr.emu129.application.port.out.AuctionHouseRepository;
import fr.emu129.application.port.out.AuctionRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.exchange.AuctionService;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.auction.AuctionHouse;
import fr.emu129.domain.auction.AuctionListing;
import fr.emu129.domain.auction.LotSize;
import fr.emu129.domain.bot.BotHabits;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.Wearer;

/**
 * Un bot qui fait ses affaires comme un joueur : il porte ce qu'il a trouvé de mieux, vend le reste à l'hôtel de vente, et y
 * achète de quoi s'équiper et manger, avec les seuls kamas qu'il a gagnés.
 */
public final class BotTrader implements BotBusiness {

    private static final int WHOLE = 100;
    private static final int LOTS_PER_VISIT = 3;
    /** Au-delà, ce marché est saturé : il garde son lot pour plus tard. */
    private static final int CROWDED_LISTINGS = 6;
    /** Un objet bon marché ne se vend pas à l'unité. */
    private static final long WORTH_SELLING_ALONE = 200;
    /** Objets de la saison que tous les bots de ce serveur mettent en vente chaque jour. */
    private static final int SEASON_SALES_A_DAY = 30;
    /** Exemplaires d'un même objet de la saison en vente dans un hôtel, joueurs compris, au-delà desquels il attend. */
    private static final int SEASON_LISTINGS = 3;
    private static final int LOWEST_PERCENT = 60;
    private static final int HIGHEST_PERCENT = 120;
    /** Jamais plus de cette part de sa bourse dans un seul achat. */
    private static final int GEAR_BUDGET_PERCENT = 40;
    private static final int FOOD_BUDGET_PERCENT = 5;
    private static final int SUPPLIES_BUDGET_PERCENT = 15;
    private static final int HUNGER_CHANCE = 30;
    private static final int HOUSES_PER_VISIT = 4;
    private static final int LOOKS_PER_HOUSE = 5;
    private static final int MAX_STACKS = 60;
    private static final int MAX_QUANTITY = 300;
    /** Pain, poisson et viande comestibles. */
    private static final Set<Integer> FOOD_TYPES = Set.of(33, 49, 69);
    /** Il choisit son équipement parmi ceux-là ; ses armes et ses familiers restent ceux qu'il trouve. */
    private static final Set<EquipmentSlot> WORN = Set.of(EquipmentSlot.AMULET, EquipmentSlot.LEFT_RING,
            EquipmentSlot.RIGHT_RING, EquipmentSlot.BELT, EquipmentSlot.BOOTS, EquipmentSlot.HAT, EquipmentSlot.CAPE);

    private final AuctionService auctions;
    private final AuctionHouseRepository houses;
    private final AuctionRepository listings;
    private final Inventories inventories;
    private final PresenceRegistry presence;
    private final BotSupplies supplies;
    private final BotPrices prices;
    private final BotStudies studies;
    private final Clock clock;
    private final RandomGenerator random;
    private List<AuctionHouse> known = List.of();
    private LocalDate day = LocalDate.MIN;
    private int purchases;
    private int seasonSales;

    /**
     * @param studies ce qu'il fait des objets de la saison
     * @param clock   à l'heure du serveur : elle décide de l'heure à laquelle les achats du jour repartent de zéro
     */
    public BotTrader(AuctionService auctions, AuctionHouseRepository houses, AuctionRepository listings,
                     Inventories inventories, PresenceRegistry presence, BotSupplies supplies,
                     BotStudies studies, Clock clock, RandomGenerator random) {
        this.auctions = Objects.requireNonNull(auctions, "auctions");
        this.houses = Objects.requireNonNull(houses, "houses");
        this.listings = Objects.requireNonNull(listings, "listings");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.supplies = Objects.requireNonNull(supplies, "supplies");
        this.studies = Objects.requireNonNull(studies, "studies");
        this.prices = new BotPrices(listings, studies::worthOf);
        this.clock = Objects.requireNonNull(clock, "clock");
        this.random = Objects.requireNonNull(random, "random");
    }

    @Override
    public List<Offer> offersOf(CharacterId bot) {
        return listings.findBySeller(new AccountId(bot.value())).stream()
                .map(listing -> new Offer(nameOf(listing), listing.price())).toList();
    }

    private static String nameOf(AuctionListing listing) {
        int count = listing.lot().quantity();
        return count == 1 ? listing.template().name() : count + " " + listing.template().name();
    }

    @Override
    public synchronized int purchasesToday(Instant now) {
        LocalDate today = LocalDate.ofInstant(now, clock.getZone());
        if (!today.equals(day)) {
            day = today;
            purchases = 0;
            seasonSales = 0;
        }
        return purchases;
    }

    @Override
    public synchronized void unpack(CharacterId bot) {
        dressUp(bot);
        studies.study(bot);
    }

    @Override
    public synchronized void visitMarket(CharacterId bot, BotHabits habits, Instant now) {
        if (known.isEmpty()) {
            known = houses.findAll();
        }
        supplies.craft(bot);
        dressUp(bot);
        withdrawSeasonal(bot);
        studies.study(bot);
        if (habits.selling()) {
            sellLoot(bot, now);
        }
        tidy(bot);
        if (habits.buying()) {
            buyGear(bot, habits, now);
            buyLesson(bot, habits, now);
            buySupplies(bot, habits, now);
            if (random.nextInt(WHOLE) < HUNGER_CHANCE) {
                eat(bot, habits, now);
            }
        }
    }

    // ------------------------------------------------------------------ s'habiller

    private void dressUp(CharacterId bot) {
        for (Item item : inventories.of(bot).items()) {
            if (!item.isEquipped()) {
                wear(bot, item);
            }
        }
    }

    private void wear(CharacterId bot, Item item) {
        Inventory inventory = inventories.of(bot);
        Wearer wearer = wearer(bot);
        slotFor(inventory, wearer, item.template()).ifPresent(slot -> {
            if (inventory.move(item.id(), Optional.of(slot), wearer) instanceof Inventory.MoveResult.Moved moved) {
                inventories.apply(bot, inventory, moved.changes());
            }
        });
    }

    /** L'emplacement où cet objet serait mieux que ce qu'il porte : un vide d'abord, sinon l'objet du plus bas niveau. */
    private static Optional<EquipmentSlot> slotFor(Inventory inventory, Wearer wearer, ItemTemplate template) {
        if (template.level() > wearer.level().value() || !inventory.meetsConditions(template, wearer)
                || inventory.wornTemplateIds().contains(template.id())) {
            return Optional.empty();
        }
        return template.superType().slots().stream().filter(WORN::contains)
                .filter(slot -> wornLevel(inventory, slot) < template.level())
                .min(Comparator.<EquipmentSlot>comparingInt(slot -> wornLevel(inventory, slot))
                        .thenComparing(Comparator.naturalOrder()));
    }

    private static int wornLevel(Inventory inventory, EquipmentSlot slot) {
        return inventory.equippedIn(slot).map(item -> item.template().level()).orElse(0);
    }

    private Wearer wearer(CharacterId bot) {
        return Wearer.atLevel(presence.find(bot).map(player -> player.character().level()).orElse(new Level(Level.MIN)));
    }

    // ------------------------------------------------------------------ vendre

    /** Les objets de la saison qu'il ne vend pas, ou qu'il avait bradés, reviennent dans son sac. */
    private void withdrawSeasonal(CharacterId bot) {
        listings.findBySeller(new AccountId(bot.value())).stream()
                .filter(listing -> studies.isSeasonal(listing.template())
                        && (studies.worthOf(listing.template()).isEmpty() || prices.isGivenAway(listing)))
                .forEach(listing -> auctions.withdrawListing(bot, listing.id()));
    }

    /** Ce qu'il peut vendre, à l'hôtel de vente ou sur son étal. */
    private Stream<Item> goodsOf(CharacterId bot) {
        Set<Integer> kept = supplies.keptBy(bot);
        return inventories.of(bot).items().stream().filter(item -> item.canLeaveBag()
                && !kept.contains(item.template().id()) && isForSale(bot, item.template()));
    }

    /** De la saison, il ne vend que ce qui a une valeur et ne lui sert pas. */
    private boolean isForSale(CharacterId bot, ItemTemplate template) {
        return !studies.isSeasonal(template)
                || studies.worthOf(template).isPresent() && !studies.keeps(bot, template);
    }

    /** Les joueurs doivent garder l'envie de les gagner : à la pièce, et peu à la fois. */
    private boolean isSeasonSaleRefused(AuctionHouse house, ItemTemplate template, Instant now) {
        purchasesToday(now);
        return seasonSales >= SEASON_SALES_A_DAY
                || listings.findByTemplate(house.mapId(), template.id()).size() >= SEASON_LISTINGS;
    }

    private void sellLoot(CharacterId bot, Instant now) {
        List<Item> goods = new ArrayList<>(goodsOf(bot).toList());
        Collections.shuffle(goods, random);
        int sold = 0;
        for (Item item : goods) {
            if (sold == LOTS_PER_VISIT) {
                return;
            }
            Optional<AuctionHouse> house = usualHouse(bot, item.template());
            if (house.isPresent() && sell(bot, house.get(), item, now)) {
                sold++;
            }
        }
    }

    private boolean sell(CharacterId bot, AuctionHouse house, Item item, Instant now) {
        boolean seasonal = studies.isSeasonal(item.template());
        if (seasonal && isSeasonSaleRefused(house, item.template(), now)) {
            return false;
        }
        long fair = prices.fairPrice(house, item.template(), now);
        Optional<LotSize> lot = seasonal ? Optional.of(LotSize.ONE) : lotOf(item, fair);
        if (lot.isEmpty()) {
            return false;
        }
        List<AuctionListing> rivals = listings.findByTemplate(house.mapId(), item.template().id()).stream()
                .filter(listing -> listing.lot() == lot.get()).toList();
        if (rivals.size() >= CROWDED_LISTINGS) {
            return false;
        }
        long price = askingPrice(item.template(), lot.get(), fair, rivals.stream().findFirst().map(AuctionListing::price));
        boolean listed = auctions.sellIn(house, bot, item.id().value(), lot.get(), price) instanceof SaleOutcome.Listed;
        if (listed && seasonal) {
            seasonSales++;
        }
        return listed;
    }

    private static Optional<LotSize> lotOf(Item item, long fair) {
        if (item.quantity() >= LotSize.HUNDRED.quantity()) {
            return Optional.of(LotSize.HUNDRED);
        }
        if (item.quantity() >= LotSize.TEN.quantity()) {
            return Optional.of(LotSize.TEN);
        }
        return item.template().superType().isEquipment() || fair >= WORTH_SELLING_ALONE
                ? Optional.of(LotSize.ONE) : Optional.empty();
    }

    /**
     * Ce qu'il mettrait sur un étal, au prix de l'hôtel de vente où il vendrait cet objet.
     * Rien de la saison : elle se compte.
     */
    public synchronized Map<ItemId, Long> pricesOf(CharacterId bot, Instant now) {
        if (known.isEmpty()) {
            known = houses.findAll();
        }
        return goodsOf(bot).filter(item -> !studies.isSeasonal(item.template()))
                .collect(Collectors.toMap(Item::id, item -> usualHouse(bot, item.template())
                        .map(house -> prices.fairPrice(house, item.template(), now))
                        .orElseGet(() -> prices.worth(item.template()))));
    }

    /** Un peu moins cher que le voisin, sans brader ; et jamais sous ce qu'en donnerait un marchand. */
    private long askingPrice(ItemTemplate template, LotSize lot, long fair, Optional<Long> cheapest) {
        long worth = Math.multiplyExact(fair, lot.quantity());
        long wanted = worth * random.nextInt(90, 111) / WHOLE;
        long undercut = cheapest.map(price -> Math.min(price - 1, price * random.nextInt(97, 100) / WHOLE)).orElse(wanted);
        long lowest = Math.max(worth * LOWEST_PERCENT / WHOLE, template.resalePrice(lot.quantity()) + 1);
        if (studies.isSeasonal(template)) {
            lowest = Math.max(lowest, prices.lowestPrice(template) * lot.quantity());
        }
        return Math.max(lowest, Math.min(wanted, undercut));
    }

    /** Chacun a ses habitudes : toujours le même hôtel pour le même genre d'objets. */
    private Optional<AuctionHouse> usualHouse(CharacterId bot, ItemTemplate template) {
        List<AuctionHouse> open = known.stream()
                .filter(house -> house.acceptsType(template) && house.acceptsLevel(template)).toList();
        return open.isEmpty() ? Optional.empty() : Optional.of(open.get((int) (bot.value() % open.size())));
    }

    /** Il jette ce qui l'encombre, en commençant par ce qui vaut le moins. */
    private void tidy(CharacterId bot) {
        List<Item> stock = inventories.of(bot).items().stream().filter(item -> !item.isEquipped())
                .sorted(Comparator.comparingLong(this::worth).reversed()).toList();
        for (int rank = 0; rank < stock.size(); rank++) {
            Item item = stock.get(rank);
            int kept = rank < MAX_STACKS && !item.isBound() ? Math.min(item.quantity(), MAX_QUANTITY) : 0;
            if (kept < item.quantity()) {
                Inventory inventory = inventories.of(bot);
                inventory.remove(item.id(), item.quantity() - kept)
                        .ifPresent(changes -> inventories.apply(bot, inventory, changes));
            }
        }
    }

    private long worth(Item item) {
        return prices.worth(item.template()) * item.quantity();
    }

    // ------------------------------------------------------------------ acheter

    private void buyGear(CharacterId bot, BotHabits habits, Instant now) {
        Wearer wearer = wearer(bot);
        Inventory inventory = inventories.of(bot);
        for (AuctionHouse house : someHouses()) {
            List<ItemTemplate> wanted = shuffled(listings.findTemplatesOnSale(house.mapId()).stream()
                    .filter(template -> slotFor(inventory, wearer, template).isPresent()).toList());
            for (ItemTemplate template : wanted.subList(0, Math.min(LOOKS_PER_HOUSE, wanted.size()))) {
                if (buy(bot, house, template, GEAR_BUDGET_PERCENT, habits, now)) {
                    dressUp(bot);
                    return;
                }
            }
        }
    }

    /** Un parchemin de la saison qu'il peut lire, et il le lit. */
    private void buyLesson(CharacterId bot, BotHabits habits, Instant now) {
        for (AuctionHouse house : shuffled(known)) {
            List<ItemTemplate> lessons = shuffled(listings.findTemplatesOnSale(house.mapId()).stream()
                    .filter(template -> studies.canLearn(bot, template)).toList());
            for (ItemTemplate lesson : lessons.subList(0, Math.min(LOOKS_PER_HOUSE, lessons.size()))) {
                if (buy(bot, house, lesson, GEAR_BUDGET_PERCENT, habits, now)) {
                    studies.study(bot);
                    return;
                }
            }
        }
    }

    /** De quoi avancer son ouvrage : un lot de chaque ingrédient qui lui manque. */
    private void buySupplies(CharacterId bot, BotHabits habits, Instant now) {
        supplies.wantedBy(bot).forEach((templateId, quantity) -> {
            for (AuctionHouse house : shuffled(known)) {
                Optional<ItemTemplate> wanted = listings.findByTemplate(house.mapId(), templateId).stream()
                        .map(AuctionListing::template).findFirst();
                if (wanted.isPresent() && buy(bot, house, wanted.get(), SUPPLIES_BUDGET_PERCENT, habits, now)) {
                    return;
                }
            }
        });
    }

    private void eat(CharacterId bot, BotHabits habits, Instant now) {
        for (AuctionHouse house : someHouses()) {
            if (Collections.disjoint(house.itemTypes(), FOOD_TYPES)) {
                continue;
            }
            List<ItemTemplate> menu = shuffled(listings.findTemplatesOnSale(house.mapId()).stream()
                    .filter(template -> FOOD_TYPES.contains(template.typeId())).toList());
            for (ItemTemplate meal : menu.subList(0, Math.min(LOOKS_PER_HOUSE, menu.size()))) {
                if (buy(bot, house, meal, FOOD_BUDGET_PERCENT, habits, now)) {
                    // Mangé sur-le-champ : il ne le revendra pas.
                    inventories.take(bot, meal.id(), LotSize.HUNDRED.quantity());
                    return;
                }
            }
        }
    }

    /** Le lot le moins cher, s'il est à un prix raisonnable et dans ses moyens. */
    private boolean buy(CharacterId bot, AuctionHouse house, ItemTemplate template, int budgetPercent, BotHabits habits,
                        Instant now) {
        if (purchasesToday(now) >= habits.dailyPurchases()) {
            return false;
        }
        long budget = inventories.kamasOf(bot).orElseThrow().amount() * budgetPercent / WHOLE;
        long highest = prices.fairPrice(house, template, now) * HIGHEST_PERCENT / WHOLE;
        Optional<AuctionListing> offer = listings.findByTemplate(house.mapId(), template.id()).stream()
                .filter(listing -> listing.seller().value() != bot.value() && listing.price() <= budget
                        && listing.price() <= highest * listing.lot().quantity())
                .filter(listing -> listing.lot() == LotSize.ONE
                        || !template.superType().isEquipment() && !studies.isSeasonal(template))
                .findFirst();
        if (offer.isEmpty() || auctions.buyListing(bot, offer.get().id()) != PurchaseOutcome.BOUGHT) {
            return false;
        }
        purchases++;
        return true;
    }

    private List<AuctionHouse> someHouses() {
        List<AuctionHouse> shuffled = shuffled(known);
        return shuffled.subList(0, Math.min(HOUSES_PER_VISIT, shuffled.size()));
    }

    private <T> List<T> shuffled(List<T> choices) {
        List<T> shuffled = new ArrayList<>(choices);
        Collections.shuffle(shuffled, random);
        return shuffled;
    }
}
