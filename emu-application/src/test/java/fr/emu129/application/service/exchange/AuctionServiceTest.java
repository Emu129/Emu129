package fr.emu129.application.service.exchange;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryAuctionRepository;
import fr.emu129.application.fake.InMemoryBankRepository;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryItemTemplates;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryMonsterRepository;
import fr.emu129.application.fake.InMemoryNpcRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemoryTeleporters;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.exchange.AuctionOpening;
import fr.emu129.application.port.in.exchange.AuctionUseCase.PurchaseOutcome;
import fr.emu129.application.port.in.exchange.AuctionUseCase.SaleOutcome;
import fr.emu129.application.port.in.exchange.AuctionUseCase.SaleRefusal;
import fr.emu129.application.port.in.exchange.AuctionUseCase.WithdrawalOutcome;
import fr.emu129.application.port.in.exchange.ExchangeUseCase.TradeRequest;
import fr.emu129.application.port.out.AuctionEvent;
import fr.emu129.application.port.out.ExchangeNotification;
import fr.emu129.application.service.character.Lives;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.auction.AuctionHouse;
import fr.emu129.domain.auction.AuctionLine;
import fr.emu129.domain.auction.AuctionListing;
import fr.emu129.domain.auction.AuctionNotice;
import fr.emu129.domain.auction.LotSize;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.npc.Npc;
import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.npc.NpcTemplate;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPopulator;
import fr.emu129.domain.world.Orientation;

/** Un hôtel de vente, un vendeur et un acheteur de deux comptes différents. */
class AuctionServiceTest {

    private static final int MARKET = 7411;
    private static final int HAT_TYPE = 16;
    private static final int BREAD_TYPE = 33;
    private static final ItemTemplate BREAD = new ItemTemplate(468, "Pain", BREAD_TYPE, ItemSuperType.FOOD, 1, 1, 15,
            List.of());
    private static final ItemTemplate HAT = new ItemTemplate(8243, "Coiffe du Bouftou", HAT_TYPE, ItemSuperType.HAT, 1,
            5, 1000, List.of(new ItemEffect(125, 10, 20)));
    private static final ItemTemplate HIGH_HAT = new ItemTemplate(8244, "Grande coiffe", HAT_TYPE, ItemSuperType.HAT,
            60, 5, 1000, List.of());
    private static final ItemTemplate WOOD = new ItemTemplate(303, "Bois de Frêne", 38, ItemSuperType.RESOURCE, 1, 5,
            1, List.of());
    private static final AuctionHouse HOUSE = new AuctionHouse(MARKET, 575, Set.of(BREAD_TYPE, HAT_TYPE), 2, 50, 3,
            Duration.ofHours(72));

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final TestClock clock = new TestClock();
    private final Lives lives = new Lives(characters, presence, clock);
    private final InMemoryNpcRepository npcs = new InMemoryNpcRepository();
    private final MapPopulations populations = new MapPopulations(npcs, new InMemoryMonsterRepository(),
            new InMemoryTeleporters(), new MapPopulator(new SplittableRandom(1)));
    private final InMemoryInventoryRepository inventoryRepository = new InMemoryInventoryRepository();
    private final Inventories inventories = new Inventories(inventoryRepository, characters, presence,
            new FixedExperience(), lives);
    private final InMemoryItemTemplates templates = new InMemoryItemTemplates().save(BREAD, HAT, HIGH_HAT, WOOD);
    private final EnterGameService enterGame = new EnterGameService(maps, inventories, presence,
            new RecordingEventPublisher(), characters, new MapPosition(MARKET, 311));
    private final InMemoryBankRepository banks = new InMemoryBankRepository();
    private final InMemoryAuctionRepository listings = new InMemoryAuctionRepository();
    private final ExchangeService exchange = new ExchangeService(presence, maps, populations, templates, inventories,
            banks, new SplittableRandom(7));
    private final AuctionService auctions = new AuctionService(exchange, presence,
            mapId -> mapId == MARKET ? Optional.of(HOUSE) : Optional.empty(), listings, templates, inventories, clock);
    private final RecordingConnection sellerConnection = new RecordingConnection();
    private final RecordingConnection buyerConnection = new RecordingConnection();
    private final PlayerCharacter seller;
    private final PlayerCharacter buyer;
    private final int clerk;
    private final int guard;

    AuctionServiceTest() {
        maps.saveAll(List.of(new GameMap(MARKET, "v", "", 15, 17, MapCoordinates.UNKNOWN, "HhGaeaaaaa".repeat(479))));
        npcs.saveTemplates(List.of(
                new NpcTemplate(575, "Vendeur", 9048, 100, 100, 0, -1, -1, -1, "0,0,0,0", -1, 0, -1),
                new NpcTemplate(101, "Garde", 9048, 100, 100, 0, -1, -1, -1, "0,0,0,0", -1, 0, -1)));
        npcs.saveSpawns(List.of(new NpcSpawn(575, new MapPosition(MARKET, 200), Orientation.SOUTH_WEST),
                new NpcSpawn(101, new MapPosition(MARKET, 202), Orientation.SOUTH_WEST)));
        seller = character(1, "Vendeur", 1_000);
        buyer = character(2, "Acheteur", 5_000);
        enterGame.enterGame(seller, sellerConnection);
        enterGame.enterGame(buyer, buyerConnection);
        List<Npc> population = populations.of(maps.findById(MARKET).orElseThrow()).npcs();
        clerk = population.stream().filter(npc -> npc.template().id() == 575).findFirst().orElseThrow().actorId();
        guard = population.stream().filter(npc -> npc.template().id() == 101).findFirst().orElseThrow().actorId();
        sellerConnection.received().clear();
        buyerConnection.received().clear();
    }

    private PlayerCharacter character(long account, String name, long kamas) {
        return characters.add(new CharacterDraft(new AccountId(account), new CharacterName(name), Breed.IOP,
                Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, new Kamas(kamas),
                new MapPosition(MARKET, 100)));
    }

    private long kamasOf(PlayerCharacter character) {
        return characters.findById(character.id()).orElseThrow().kamas().amount();
    }

    private List<Item> itemsOf(PlayerCharacter character) {
        return inventoryRepository.load(character.id()).items();
    }

    private Item give(PlayerCharacter owner, ItemTemplate template, int quantity, ItemEffect... effects) {
        return inventoryRepository.add(owner.id(),
                new ItemDraft(template, quantity, Optional.empty(), List.of(effects)));
    }

    private AuctionListing list(Item item, int lotRank, long price) {
        SaleOutcome outcome = auctions.sell(seller.id(), item.id().value(), lotRank, price);
        assertThat(outcome).isInstanceOf(SaleOutcome.Listed.class);
        return ((SaleOutcome.Listed) outcome).listing();
    }

    private void openBoth() {
        auctions.open(seller.id(), clerk, true);
        auctions.open(buyer.id(), clerk, false);
    }

    private static List<AuctionEvent> eventsOf(RecordingConnection connection) {
        return connection.received().stream().filter(ExchangeNotification.AuctionChanged.class::isInstance)
                .map(event -> ((ExchangeNotification.AuctionChanged) event).event()).toList();
    }

    @Test
    void onlyTheClerkOpensTheHouseAndOnlyToFreePlayers() {
        assertThat(auctions.open(seller.id(), guard, true)).isInstanceOf(AuctionOpening.Refused.class);
        assertThat(auctions.open(seller.id(), clerk, true))
                .isEqualTo(new AuctionOpening.Opened(HOUSE, false, List.of()));
        assertThat(auctions.open(seller.id(), clerk, false))
                .as("from one window to the other").isEqualTo(new AuctionOpening.Opened(HOUSE, true, List.of()));

        assertThat(exchange.requestTrade(buyer.id(), seller.id().value())).isEqualTo(TradeRequest.BUSY);
        exchange.leave(seller.id());
        assertThat(exchange.requestTrade(buyer.id(), seller.id().value())).isEqualTo(TradeRequest.SENT);
        assertThat(auctions.open(seller.id(), clerk, true)).isInstanceOf(AuctionOpening.Refused.class);
    }

    @Test
    void sellingTakesTheLotAndTheTax() {
        Item bread = give(seller, BREAD, 15);
        openBoth();

        AuctionListing listing = list(bread, 2, 500);

        assertThat(listing.lot()).isEqualTo(LotSize.TEN);
        assertThat(listing.expiresAt()).isEqualTo(clock.instant().plus(HOUSE.listingTime()));
        assertThat(kamasOf(seller)).isEqualTo(990);
        assertThat(itemsOf(seller)).extracting(Item::quantity).containsExactly(5);
        assertThat(((AuctionOpening.Opened) auctions.open(seller.id(), clerk, true)).listings())
                .containsExactly(listing);
    }

    @Test
    void sellingIsRefusedOutsideTheRulesOfTheHouse() {
        Item bread = give(seller, BREAD, 50);
        Item wood = give(seller, WOOD, 1);
        Item highHat = give(seller, HIGH_HAT, 1);
        long breadId = bread.id().value();
        assertThat(auctions.sell(seller.id(), breadId, 1, 10))
                .isEqualTo(new SaleOutcome.Refused(SaleRefusal.NOT_SELLING));
        openBoth();

        assertThat(auctions.sell(seller.id(), wood.id().value(), 1, 10))
                .isEqualTo(new SaleOutcome.Refused(SaleRefusal.NOT_ACCEPTED));
        assertThat(auctions.sell(seller.id(), highHat.id().value(), 1, 10))
                .isEqualTo(new SaleOutcome.Refused(SaleRefusal.NOT_ACCEPTED));
        assertThat(auctions.sell(seller.id(), breadId, 3, 10))
                .as("not a hundred of them").isEqualTo(new SaleOutcome.Refused(SaleRefusal.INVALID));
        assertThat(auctions.sell(seller.id(), breadId, 4, 10))
                .isEqualTo(new SaleOutcome.Refused(SaleRefusal.INVALID));
        assertThat(auctions.sell(seller.id(), breadId, 1, 0)).isEqualTo(new SaleOutcome.Refused(SaleRefusal.INVALID));
        assertThat(auctions.sell(seller.id(), breadId, 1, -5)).isEqualTo(new SaleOutcome.Refused(SaleRefusal.INVALID));
        assertThat(auctions.sell(seller.id(), breadId, 1, Long.MAX_VALUE))
                .isEqualTo(new SaleOutcome.Refused(SaleRefusal.INVALID));
        assertThat(auctions.sell(seller.id(), breadId, 1, 1_000_000))
                .isEqualTo(new SaleOutcome.Refused(SaleRefusal.TAX_TOO_HIGH));
        for (int i = 0; i < 3; i++) {
            list(bread, 1, 10);
        }
        assertThat(auctions.sell(seller.id(), breadId, 1, 10))
                .isEqualTo(new SaleOutcome.Refused(SaleRefusal.TOO_MANY_LISTINGS));

        assertThat(kamasOf(seller)).isEqualTo(997);
        assertThat(itemsOf(seller)).extracting(Item::quantity).containsExactly(47, 1, 1);
    }

    @Test
    void withdrawingGivesTheItemsBackButNotTheTax() {
        Item bread = give(seller, BREAD, 10);
        openBoth();
        AuctionListing listing = list(bread, 2, 500);
        auctions.open(buyer.id(), clerk, true);
        assertThat(auctions.withdraw(buyer.id(), listing.id())).as("someone else's lot")
                .isEqualTo(WithdrawalOutcome.UNKNOWN_LISTING);

        assertThat(auctions.withdraw(seller.id(), listing.id())).isEqualTo(WithdrawalOutcome.WITHDRAWN);
        assertThat(auctions.withdraw(seller.id(), listing.id())).isEqualTo(WithdrawalOutcome.UNKNOWN_LISTING);

        assertThat(itemsOf(seller)).extracting(Item::quantity).containsExactly(10);
        assertThat(kamasOf(seller)).isEqualTo(990);
    }

    @Test
    void buyersSeeTheBestPriceOfIdenticalItems() {
        Item good = give(seller, HAT, 1, ItemEffect.fixed(125, 20));
        Item same = give(seller, HAT, 1, ItemEffect.fixed(125, 20));
        Item bad = give(seller, HAT, 1, ItemEffect.fixed(125, 10));
        openBoth();
        list(good, 1, 900);
        list(same, 1, 800);
        list(bad, 1, 300);

        assertThat(auctions.browseType(buyer.id(), HAT_TYPE)).contains(List.of(HAT.id()));
        assertThat(auctions.browseType(buyer.id(), BREAD_TYPE)).contains(List.of());
        assertThat(auctions.browseType(buyer.id(), 38)).as("not sold here").isEmpty();
        List<AuctionLine> lines = auctions.browseTemplate(buyer.id(), HAT.id()).orElseThrow();
        assertThat(lines).extracting(AuctionLine::prices)
                .containsExactly(Map.of(LotSize.ONE, 300L), Map.of(LotSize.ONE, 800L));
        assertThat(lines).extracting(AuctionLine::ownLots).containsOnly(Set.of());
        assertThat(auctions.browseTemplate(seller.id(), HAT.id()).orElseThrow()).as("the seller compares the prices")
                .extracting(AuctionLine::ownLots).containsOnly(Set.of(LotSize.ONE));
    }

    @Test
    void buyingPaysTheBankOfTheSellerAndShowsTheNextPrice() {
        Item bread = give(seller, BREAD, 30);
        openBoth();
        AuctionListing cheap = list(bread, 2, 400);
        list(bread, 2, 500);
        auctions.browseType(buyer.id(), BREAD_TYPE);
        int line = auctions.browseTemplate(buyer.id(), BREAD.id()).orElseThrow().getFirst().id();
        buyerConnection.received().clear();

        assertThat(auctions.buy(buyer.id(), line, 2, 500)).as("not the best price any more")
                .isEqualTo(PurchaseOutcome.NO_LONGER_AVAILABLE);
        assertThat(auctions.buy(buyer.id(), line, 1, 400)).isEqualTo(PurchaseOutcome.NO_LONGER_AVAILABLE);
        assertThat(auctions.buy(buyer.id(), 99, 2, 400)).isEqualTo(PurchaseOutcome.NO_LONGER_AVAILABLE);
        assertThat(auctions.buy(buyer.id(), line, 2, 400)).isEqualTo(PurchaseOutcome.BOUGHT);

        assertThat(kamasOf(buyer)).isEqualTo(4_600);
        assertThat(itemsOf(buyer)).extracting(Item::quantity).containsExactly(10);
        assertThat(banks.load(new AccountId(1)).kamas()).isEqualTo(new Kamas(400));
        assertThat(eventsOf(sellerConnection)).contains(
                new AuctionEvent.ListingEnded(new AuctionNotice(AuctionNotice.Kind.SOLD, BREAD.id(), 10, 400)),
                new AuctionEvent.ListingRemoved(cheap.id()));
        assertThat(eventsOf(buyerConnection)).containsExactly(new AuctionEvent.LineChanged(
                new AuctionLine(line, BREAD, List.of(), Map.of(LotSize.TEN, 500L), Set.of())));
        assertThat(auctions.averagePrice(buyer.id(), BREAD.id())).isEqualTo(OptionalLong.of(40));
        assertThat(auctions.takeNotices(seller.id())).as("already told").isEmpty();

        buyerConnection.received().clear();
        assertThat(auctions.buy(buyer.id(), line, 2, 500)).isEqualTo(PurchaseOutcome.BOUGHT);
        assertThat(eventsOf(buyerConnection)).containsExactly(new AuctionEvent.LineRemoved(line),
                new AuctionEvent.TemplateDisappeared(BREAD.id()));
        clock.advance(AuctionService.AVERAGE_PERIOD.plusDays(1));
        assertThat(auctions.averagePrice(buyer.id(), BREAD.id())).isEmpty();
    }

    @Test
    void buyingNeedsTheKamas() {
        Item bread = give(seller, BREAD, 1);
        openBoth();
        list(bread, 1, 5_001);
        int line = auctions.browseTemplate(buyer.id(), BREAD.id()).orElseThrow().getFirst().id();

        assertThat(auctions.buy(buyer.id(), line, 1, 5_001)).isEqualTo(PurchaseOutcome.NOT_ENOUGH_KAMAS);
        exchange.leave(buyer.id());
        assertThat(auctions.buy(buyer.id(), line, 1, 5_001)).isEqualTo(PurchaseOutcome.NOT_BUYING);
        assertThat(kamasOf(buyer)).isEqualTo(5_000);
        assertThat(itemsOf(buyer)).isEmpty();
    }

    @Test
    void newListingsAppearToThoseWhoBrowse() {
        Item bread = give(seller, BREAD, 2);
        openBoth();
        auctions.browseType(buyer.id(), BREAD_TYPE);
        auctions.browseTemplate(buyer.id(), BREAD.id());

        list(bread, 1, 50);
        list(bread, 1, 40);

        assertThat(eventsOf(buyerConnection)).hasSize(3).first()
                .isEqualTo(new AuctionEvent.TemplateAppeared(BREAD.id()));
        assertThat(((AuctionEvent.LineChanged) eventsOf(buyerConnection).getLast()).line().prices())
                .isEqualTo(Map.of(LotSize.ONE, 40L));
    }

    @Test
    void aSellerSeesTheLinesChangeAndWhichLotsAreTheirs() {
        Item bread = give(seller, BREAD, 2);
        openBoth();
        assertThat(auctions.browseTemplate(seller.id(), BREAD.id())).contains(List.of());

        AuctionListing first = list(bread, 1, 50);
        assertThat(((AuctionEvent.LineChanged) eventsOf(sellerConnection).getLast()).line().ownLots())
                .containsExactly(LotSize.ONE);

        auctions.withdraw(seller.id(), first.id());
        assertThat(eventsOf(sellerConnection).getLast()).isInstanceOf(AuctionEvent.LineRemoved.class);
    }

    @Test
    void anAbsentSellerLearnsOfTheSaleWhenComingBack() {
        Item bread = give(seller, BREAD, 1);
        openBoth();
        list(bread, 1, 50);
        exchange.leave(seller.id());
        presence.remove(seller.id());
        int line = auctions.browseTemplate(buyer.id(), BREAD.id()).orElseThrow().getFirst().id();
        assertThat(auctions.buy(buyer.id(), line, 1, 50)).isEqualTo(PurchaseOutcome.BOUGHT);

        enterGame.enterGame(characters.findById(seller.id()).orElseThrow(), sellerConnection);
        assertThat(auctions.takeNotices(seller.id()))
                .containsExactly(new AuctionNotice(AuctionNotice.Kind.SOLD, BREAD.id(), 1, 50));
        assertThat(auctions.takeNotices(seller.id())).isEmpty();
        assertThat(banks.load(new AccountId(1)).kamas()).isEqualTo(new Kamas(50));
    }

    @Test
    void expiredLotsGoBackToTheBank() {
        Item bread = give(seller, BREAD, 10);
        openBoth();
        AuctionListing listing = list(bread, 2, 500);
        assertThat(auctions.returnExpiredListings()).isZero();
        int line = auctions.browseTemplate(buyer.id(), BREAD.id()).orElseThrow().getFirst().id();

        clock.advance(HOUSE.listingTime());
        assertThat(auctions.buy(buyer.id(), line, 2, 500)).isEqualTo(PurchaseOutcome.NO_LONGER_AVAILABLE);
        assertThat(auctions.returnExpiredListings()).isEqualTo(1);

        assertThat(banks.load(new AccountId(1)).items().items()).extracting(Item::quantity).containsExactly(10);
        assertThat(eventsOf(sellerConnection)).contains(new AuctionEvent.ListingEnded(AuctionNotice.expired(listing)),
                new AuctionEvent.ListingRemoved(listing.id()));
        assertThat(eventsOf(buyerConnection)).contains(new AuctionEvent.LineRemoved(line));
        assertThat(auctions.returnExpiredListings()).isZero();
    }

    @Test
    void theSellerSeesTheKamasArriveInAnOpenBank() {
        Item bread = give(seller, BREAD, 1);
        openBoth();
        list(bread, 1, 50);
        exchange.leave(seller.id());
        exchange.openBank(seller.id());
        int line = auctions.browseTemplate(buyer.id(), BREAD.id()).orElseThrow().getFirst().id();

        auctions.buy(buyer.id(), line, 1, 50);

        assertThat(sellerConnection.received()).contains(new ExchangeNotification.BankKamasChanged(50));
    }
}
