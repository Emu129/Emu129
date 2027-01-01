package fr.emu129.application.service.bot;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedBreeds;
import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryAuctionRepository;
import fr.emu129.application.fake.InMemoryBankRepository;
import fr.emu129.application.fake.InMemoryBots;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryItemTemplates;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryMonsterRepository;
import fr.emu129.application.fake.InMemoryNpcRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemorySpellbookRepository;
import fr.emu129.application.fake.InMemoryTeleporters;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.out.AuctionHouseRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.character.Spellbooks;
import fr.emu129.application.service.exchange.AuctionService;
import fr.emu129.application.service.exchange.ExchangeService;
import fr.emu129.application.service.game.ExtensionWorld;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.auction.AuctionHouse;
import fr.emu129.domain.auction.AuctionListing;
import fr.emu129.domain.auction.LotSize;
import fr.emu129.domain.bot.BotHabits;
import fr.emu129.domain.bot.BotProfile;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.UseAction;
import fr.emu129.domain.scene.MapPopulator;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;

/** Un bot de niveau 20, un joueur qui vend, et un seul hôtel de vente. */
class BotTraderTest {

    private static final int MARKET = 7413;
    private static final AccountId PLAYER = new AccountId(1);
    private static final ItemTemplate WOOL = new ItemTemplate(384, "Laine", 57, ItemSuperType.RESOURCE, 9, 1, 1, List.of());
    private static final ItemTemplate HAT = new ItemTemplate(8243, "Coiffe", 16, ItemSuperType.HAT, 10, 5, 1000, List.of());
    private static final ItemTemplate BIG_HAT = new ItemTemplate(8244, "Haute coiffe", 16, ItemSuperType.HAT, 60, 5, 1000,
            List.of());
    private static final ItemTemplate BREAD = new ItemTemplate(468, "Pain", 33, ItemSuperType.CONSUMABLE, 1, 1, 10, List.of());
    private static final ItemTemplate PAGE = new ItemTemplate(20500, "Page cryptée", 57, ItemSuperType.CONSUMABLE, 1, 0, 0,
            List.of());
    private static final int SPELL = 2001;
    private static final int PAGE_WORTH = 500;
    private static final ItemTemplate SCROLL = new ItemTemplate(20600, "Parchemin", 57, ItemSuperType.CONSUMABLE, 5, 0, 0,
            List.of());
    private static final ItemTemplate HARD_SCROLL = new ItemTemplate(20601, "Haut parchemin", 57, ItemSuperType.CONSUMABLE, 60,
            0, 0, List.of());
    private static final ItemTemplate KEY = new ItemTemplate(20504, "Clé", 57, ItemSuperType.CONSUMABLE, 1, 0, 0, List.of());
    private static final AuctionHouse HOUSE = new AuctionHouse(MARKET, 546, Set.of(57, 16, 33), 5, 35, 5,
            Duration.ofHours(72));
    private static final BotHabits SELLING = BotHabits.DEFAULT.trading(true, false, 0);
    private static final BotHabits BUYING = BotHabits.DEFAULT.trading(false, true, 10);

    private final TestClock clock = new TestClock();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final BotRoster roster = new BotRoster(new InMemoryBots());
    private final BotAwareCharacterRepository characters = new BotAwareCharacterRepository(
            new InMemoryCharacterRepository(), roster);
    private final BotAwareInventoryRepository items = new BotAwareInventoryRepository(new InMemoryInventoryRepository(),
            roster);
    private final Inventories inventories = new Inventories(items, characters, presence, new FixedExperience(),
            new Lives(characters, presence, clock));
    private final InMemoryAuctionRepository listings = new InMemoryAuctionRepository();
    private final InMemoryBankRepository banks = new InMemoryBankRepository();
    private final InMemoryItemTemplates templates = new InMemoryItemTemplates().save(WOOL, HAT, BIG_HAT, BREAD, PAGE,
            SCROLL, HARD_SCROLL, KEY);
    private final AuctionHouseRepository houses = new AuctionHouseRepository() {
        @Override
        public Optional<AuctionHouse> findOnMap(int mapId) {
            return Optional.of(HOUSE).filter(house -> house.mapId() == mapId);
        }

        @Override
        public List<AuctionHouse> findAll() {
            return List.of(HOUSE);
        }
    };
    private final AuctionService auctions = new AuctionService(new ExchangeService(presence, new InMemoryMapRepository(),
            new MapPopulations(new InMemoryNpcRepository(), new InMemoryMonsterRepository(), new InMemoryTeleporters(),
                    new MapPopulator(new SplittableRandom(1))), templates, inventories, banks, new SplittableRandom(7)),
            presence, houses, listings, templates, inventories, clock);
    private final Set<Integer> kept = new HashSet<>();
    private final Map<Integer, Integer> wanted = new HashMap<>();
    private final BotSupplies supplies = new BotSupplies() {
        @Override
        public void craft(CharacterId bot) {
        }

        @Override
        public Set<Integer> keptBy(CharacterId bot) {
            return kept;
        }

        @Override
        public Map<Integer, Integer> wantedBy(CharacterId bot) {
            return wanted;
        }
    };
    private final Spellbooks spellbooks = new Spellbooks(
            new BotAwareSpellbookRepository(new InMemorySpellbookRepository(), roster), new FixedBreeds());
    private final ExtensionWorld season = season();
    private final BotTrader trader = new BotTrader(auctions, houses, listings, inventories, presence, supplies,
            new BotStudies(season.over(templates), season, inventories, spellbooks, presence, new SplittableRandom(5)),
            clock, new SplittableRandom(3));
    private final CharacterId bot = newBot("Marchande", 5_000);

    private static ExtensionWorld season() {
        ExtensionWorld world = new ExtensionWorld();
        world.addItem(PAGE, List.of(new UseAction.GiveOneOf(Map.of(SCROLL.id(), 1))));
        world.addItem(SCROLL, List.of(new UseAction.LearnSpell(SPELL, 3)));
        world.addItem(HARD_SCROLL, List.of(new UseAction.LearnSpell(SPELL + 1, 3)));
        world.addItem(KEY, List.of());
        world.addWorth(PAGE.id(), PAGE_WORTH);
        world.addWorth(SCROLL.id(), PAGE_WORTH * 2);
        world.addWorth(HARD_SCROLL.id(), PAGE_WORTH * 2);
        return world;
    }

    private CharacterId newBot(String name, long kamas) {
        CharacterId id = roster.newCharacterId();
        PlayerCharacter character = new CharacterDraft(new AccountId(id.value()), new CharacterName(name), Breed.IOP,
                Gender.FEMALE, new Level(20), new Progress(0, 0, 0), Colors.DEFAULT, new Kamas(kamas),
                new MapPosition(MARKET, 100)).withId(id);
        roster.add(new BotProfile(character, Inventory.EMPTY, Spellbook.EMPTY));
        presence.place(new OnlinePlayer(character, Orientation.DEFAULT, new RecordingConnection(), false));
        return id;
    }

    private void give(CharacterId owner, ItemTemplate template, int quantity, ItemEffect... effects) {
        items.add(owner, new ItemDraft(template, quantity, Optional.empty(), List.of(effects)));
    }

    private AuctionListing offer(AccountId seller, ItemTemplate template, LotSize lot, long price) {
        return listings.add(new AuctionListing(0, MARKET, seller, template, List.of(), lot, price,
                clock.instant().plus(Duration.ofHours(72))));
    }

    private void visit(CharacterId visitor, BotHabits habits, int times) {
        for (int time = 0; time < times; time++) {
            trader.visitMarket(visitor, habits, clock.instant());
        }
    }

    private long kamas(CharacterId id) {
        return characters.findById(id).orElseThrow().kamas().amount();
    }

    private List<AuctionListing> onSale(ItemTemplate template) {
        return listings.findByTemplate(MARKET, template.id());
    }

    @Test
    void itSellsItsLootByTheLotNearTheUsualPriceAndPaysTheTax() {
        give(bot, WOOL, 13);
        visit(bot, SELLING, 3);
        AuctionListing sold = onSale(WOOL).getFirst();
        assertThat(onSale(WOOL)).hasSize(1);
        assertThat(sold.lot()).isEqualTo(LotSize.TEN);
        long usual = BotPrices.usualPrice(WOOL) * 10;
        assertThat(sold.price()).isBetween(usual * 90 / 100, usual * 110 / 100);
        assertThat(items.load(bot).owned(WOOL.id())).as("too few to sell").isEqualTo(3);
        assertThat(kamas(bot)).isEqualTo(5_000 - HOUSE.taxOn(sold.price()));
        assertThat(kamas(bot)).isEqualTo(presence.find(bot).orElseThrow().character().kamas().amount());
    }

    @Test
    void itPlaysTheSeasonBeforeSellingWhatItHasLeft() {
        give(bot, PAGE, 100);
        visit(bot, SELLING, 20);
        assertThat(spellbooks.load(bot).find(SPELL)).hasValueSatisfying(slot -> assertThat(slot.level()).isEqualTo(3));
        assertThat(items.load(bot).owned(PAGE.id())).isLessThan(100);
        assertThat(onSale(PAGE)).hasSizeBetween(1, 3).allMatch(listing -> listing.lot() == LotSize.ONE
                && listing.price() >= PAGE_WORTH / 3 && listing.price() <= PAGE_WORTH * 11 / 10);
        assertThat(onSale(SCROLL)).as("it knows that spell by heart").hasSizeBetween(1, 3)
                .allMatch(listing -> listing.price() >= PAGE_WORTH * 2 / 3);
        give(bot, WOOL, 10);
        assertThat(trader.pricesOf(bot, clock.instant())).as("nothing of the season on its stand").hasSize(1);
    }

    @Test
    void theSeasonItemsOfABotNeverFloodTheMarket() {
        for (int day = 0; day < 2; day++) {
            int sold = 0;
            for (int visit = 0; visit < 50; visit++) {
                give(bot, PAGE, 20);
                visit(bot, SELLING, 1);
                List<AuctionListing> added = Stream.concat(onSale(PAGE).stream(), onSale(SCROLL).stream()).toList();
                sold += added.size();
                added.forEach(listing -> listings.delete(listing.id()));
            }
            assertThat(sold).isEqualTo(30);
            clock.advance(Duration.ofDays(1));
        }
    }

    @Test
    void itNeverSellsASeasonItemNobodyPriced() {
        give(bot, KEY, 10);
        visit(bot, SELLING, 3);
        assertThat(onSale(KEY)).isEmpty();
        assertThat(items.load(bot).owned(KEY.id())).isEqualTo(10);
    }

    @Test
    void itTakesBackTheSeasonItemsItSoldOffAndLeavesThoseOfPlayers() {
        AccountId self = new AccountId(bot.value());
        offer(self, KEY, LotSize.TEN, 70);
        offer(self, PAGE, LotSize.TEN, 70);
        AuctionListing fair = offer(self, PAGE, LotSize.ONE, PAGE_WORTH);
        AuctionListing playersOwn = offer(PLAYER, PAGE, LotSize.TEN, 70);
        visit(bot, BotHabits.DEFAULT.trading(false, false, 0), 1);
        assertThat(onSale(KEY)).isEmpty();
        assertThat(onSale(PAGE)).containsExactlyInAnyOrder(playersOwn, fair);
        assertThat(items.load(bot).owned(KEY.id())).isEqualTo(10);
    }

    @Test
    void itBuysAndReadsTheScrollItCanLearn() {
        offer(PLAYER, SCROLL, LotSize.TEN, 100);
        offer(PLAYER, HARD_SCROLL, LotSize.ONE, 100);
        AuctionListing scroll = offer(PLAYER, SCROLL, LotSize.ONE, 400);
        visit(bot, BUYING, 1);
        assertThat(onSale(SCROLL)).hasSize(1).doesNotContain(scroll);
        assertThat(onSale(HARD_SCROLL)).as("too high a level for it").hasSize(1);
        assertThat(spellbooks.load(bot).find(SPELL)).isPresent();
        assertThat(kamas(bot)).isEqualTo(4_600);
    }

    @Test
    void whatABotSoldFillsItsOwnPurse() {
        give(bot, HAT, 1, new ItemEffect(125, 5, 5));
        items.add(bot, new ItemDraft(HAT, 1, Optional.of(EquipmentSlot.HAT), List.of()));
        visit(bot, SELLING, 1);
        AuctionListing hat = onSale(HAT).getFirst();
        long before = kamas(bot);
        CharacterId buyer = newBot("Acheteuse", 100_000);
        assertThat(auctions.buyListing(buyer, hat.id()).name()).isEqualTo("BOUGHT");
        assertThat(auctions.buyListing(buyer, hat.id()).name()).isEqualTo("NO_LONGER_AVAILABLE");
        assertThat(kamas(bot)).isEqualTo(before + hat.price());
        assertThat(kamas(buyer)).isEqualTo(100_000 - hat.price());
        assertThat(banks.load(new AccountId(bot.value())).kamas()).isEqualTo(Kamas.ZERO);
    }

    @Test
    void whatNobodyBoughtComesBackToItsBag() {
        give(bot, WOOL, 10);
        visit(bot, SELLING, 1);
        assertThat(items.load(bot).items()).isEmpty();
        clock.advance(Duration.ofHours(73));
        assertThat(auctions.returnExpiredListings()).isEqualTo(1);
        assertThat(items.load(bot).owned(WOOL.id())).isEqualTo(10);

        visit(bot, SELLING, 1);
        clock.advance(Duration.ofHours(73));
        roster.forgetEveryone();
        presence.remove(bot);
        assertThat(auctions.returnExpiredListings()).as("its owner is gone for good").isEqualTo(1);
    }

    @Test
    void itAsksALittleLessThanItsRivalsButNeverSellsOff() {
        long usual = BotPrices.usualPrice(WOOL) * 10;
        offer(PLAYER, WOOL, LotSize.TEN, usual * 85 / 100);
        give(bot, WOOL, 10);
        visit(bot, SELLING, 1);
        assertThat(onSale(WOOL).getFirst().price()).isBetween(usual * 80 / 100, usual * 85 / 100 - 1);

        offer(PLAYER, WOOL, LotSize.TEN, 1);
        give(bot, WOOL, 10);
        visit(bot, SELLING, 1);
        assertThat(onSale(WOOL)).hasSize(4).filteredOn(listing -> listing.seller().value() == bot.value())
                .allMatch(listing -> listing.price() >= usual * 60 / 100);
        for (int lot = 0; lot < 5; lot++) {
            offer(PLAYER, WOOL, LotSize.TEN, usual);
        }
        give(bot, WOOL, 10);
        visit(bot, SELLING, 1);
        assertThat(onSale(WOOL)).as("too many of them already").hasSize(9);
    }

    @Test
    void itBuysTheGearOfAPlayerWearsItAndThePlayerIsPaid() {
        long price = BotPrices.usualPrice(HAT);
        offer(PLAYER, HAT, LotSize.ONE, price);
        offer(PLAYER, BIG_HAT, LotSize.ONE, 10);
        visit(bot, BUYING, 3);
        assertThat(items.load(bot).equippedIn(EquipmentSlot.HAT).map(Item::template)).contains(HAT);
        assertThat(kamas(bot)).isEqualTo(5_000 - price);
        assertThat(banks.load(PLAYER).kamas().amount()).isEqualTo(price);
        assertThat(listings.takeNotices(PLAYER)).hasSize(1);
        assertThat(onSale(BIG_HAT)).as("too high a level for it").hasSize(1);
        assertThat(trader.purchasesToday(clock.instant())).isEqualTo(1);
        clock.advance(Duration.ofDays(1));
        assertThat(trader.purchasesToday(clock.instant())).isZero();
    }

    @Test
    void itWearsWhatItFindsWithoutWaitingForTheMarket() {
        give(bot, HAT, 1);
        give(bot, BIG_HAT, 1);
        trader.unpack(bot);
        assertThat(items.load(bot).equippedIn(EquipmentSlot.HAT).map(Item::template)).contains(HAT);
    }

    @Test
    void itNeverPaysAnAbsurdPriceNorMoreThanItCanAfford() {
        long fair = BotPrices.usualPrice(HAT);
        offer(PLAYER, HAT, LotSize.ONE, fair * 121 / 100);
        visit(newBot("Riche", 100_000_000), BUYING, 5);
        assertThat(onSale(HAT)).hasSize(1);
        offer(PLAYER, HAT, LotSize.ONE, fair);
        visit(newBot("Pauvre", fair), BUYING, 5);
        assertThat(onSale(HAT)).as("it keeps most of its purse").hasSize(2);
        visit(bot, BotHabits.DEFAULT.trading(true, true, 0), 5);
        assertThat(onSale(HAT)).as("no more purchases allowed today").hasSize(2);
        visit(bot, SELLING, 5);
        assertThat(onSale(HAT)).as("purchases are off").hasSize(2);
    }

    @Test
    void accomplicesCannotSetThePriceOfAnItem() {
        BotPrices prices = new BotPrices(listings, template -> OptionalLong.empty());
        long usual = BotPrices.usualPrice(WOOL);
        listings.recordSale(offer(PLAYER, WOOL, LotSize.ONE, usual * 2), clock.instant());
        assertThat(prices.fairPrice(HOUSE, WOOL, clock.instant())).isEqualTo(usual * 2);
        listings.recordSale(offer(PLAYER, WOOL, LotSize.ONE, 900_000_000), clock.instant());
        assertThat(prices.fairPrice(HOUSE, WOOL, clock.instant())).isEqualTo(usual * 30);
    }

    @Test
    void itEatsWhatItBuysAndNeverSellsItAgain() {
        offer(PLAYER, BREAD, LotSize.TEN, 80);
        visit(bot, BotHabits.DEFAULT.trading(true, true, 10), 20);
        assertThat(onSale(BREAD)).isEmpty();
        assertThat(items.load(bot).items()).isEmpty();
        assertThat(kamas(bot)).isEqualTo(4_920);
    }

    @Test
    void itKeepsAndBuysWhatItsWorkNeeds() {
        kept.add(WOOL.id());
        wanted.put(WOOL.id(), 6);
        give(bot, WOOL, 20);
        AuctionListing dear = offer(PLAYER, WOOL, LotSize.ONE, BotPrices.usualPrice(WOOL) * 2);
        offer(PLAYER, WOOL, LotSize.TEN, BotPrices.usualPrice(WOOL) * 10);
        visit(bot, BotHabits.DEFAULT.trading(true, true, 1), 1);
        assertThat(onSale(WOOL)).containsExactly(dear);
        assertThat(items.load(bot).owned(WOOL.id())).isEqualTo(30);
    }

    @Test
    void itThrowsAwayWhatItCannotCarryAndItsStarterGear() {
        give(bot, WOOL, 1_000);
        give(bot, BIG_HAT, 1, ItemEffect.fixed(ItemEffect.BOUND, 1));
        visit(bot, BotHabits.DEFAULT.trading(false, false, 0), 1);
        assertThat(items.load(bot).items()).singleElement().satisfies(item -> {
            assertThat(item.template()).isEqualTo(WOOL);
            assertThat(item.quantity()).isEqualTo(300);
        });
    }
}
