package fr.emu129.application.service.exchange;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryBankRepository;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryItemTemplates;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryMerchantRepository;
import fr.emu129.application.fake.InMemoryMonsterRepository;
import fr.emu129.application.fake.InMemoryNpcRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemoryTeleporters;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.exchange.MerchantUseCase.OfferOutcome;
import fr.emu129.application.port.in.exchange.MerchantUseCase.StandOutcome;
import fr.emu129.application.port.in.exchange.MerchantUseCase.StandRefusal;
import fr.emu129.application.port.in.exchange.MerchantUseCase.WithdrawalOutcome;
import fr.emu129.application.port.out.ExchangeNotification;
import fr.emu129.application.port.out.ItemNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.service.character.Lives;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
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
import fr.emu129.domain.merchant.MerchantStand;
import fr.emu129.domain.merchant.Shop;
import fr.emu129.domain.merchant.ShopItem;
import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.npc.NpcTemplate;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapActor;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPopulator;
import fr.emu129.domain.world.Orientation;

/** Un joueur garnit son magasin, se déconnecte en marchand, et un autre lui achète ses objets. */
class MerchantServiceTest {

    private static final int MARKET = 7411;
    private static final int NPC_CELL = 200;
    private static final ItemTemplate BREAD = new ItemTemplate(468, "Pain", 33, ItemSuperType.FOOD, 1, 1, 15,
            List.of());
    private static final ItemTemplate HAT = new ItemTemplate(8243, "Coiffe du Bouftou", 16, ItemSuperType.HAT, 1, 5,
            1000, List.of(new ItemEffect(125, 10, 20)));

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
    private final InMemoryItemTemplates templates = new InMemoryItemTemplates().save(BREAD, HAT);
    private final EnterGameService enterGame = new EnterGameService(maps, inventories, presence,
            new RecordingEventPublisher(), characters, new MapPosition(MARKET, 311));
    private final InMemoryBankRepository banks = new InMemoryBankRepository();
    private final ExchangeService exchange = new ExchangeService(presence, maps, populations, templates, inventories,
            banks, new SplittableRandom(7));
    private final InMemoryMerchantRepository repository = new InMemoryMerchantRepository();
    private final MerchantService merchants = new MerchantService(exchange, presence, repository, characters,
            inventories, maps, populations, new SplittableRandom(3));
    private final RecordingConnection sellerConnection = new RecordingConnection();
    private final RecordingConnection buyerConnection = new RecordingConnection();
    private final PlayerCharacter seller;
    private final PlayerCharacter buyer;

    MerchantServiceTest() {
        maps.saveAll(List.of(new GameMap(MARKET, "v", "", 15, 17, MapCoordinates.UNKNOWN, "HhGaeaaaaa".repeat(479))));
        npcs.saveTemplates(List.of(
                new NpcTemplate(101, "Garde", 9048, 100, 100, 0, -1, -1, -1, "0,0,0,0", -1, 0, -1)));
        npcs.saveSpawns(List.of(new NpcSpawn(101, new MapPosition(MARKET, NPC_CELL), Orientation.SOUTH_WEST)));
        seller = character(1, "Vendeur", 1_000, 100);
        buyer = character(2, "Acheteur", 5_000, 130);
        enterGame.enterGame(seller, sellerConnection);
        enterGame.enterGame(buyer, buyerConnection);
        buyerConnection.received().clear();
    }

    private PlayerCharacter character(long account, String name, long kamas, int cell) {
        return characters.add(new CharacterDraft(new AccountId(account), new CharacterName(name), Breed.IOP,
                Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, new Kamas(kamas),
                new MapPosition(MARKET, cell)));
    }

    private long kamasOf(PlayerCharacter character) {
        return characters.findById(character.id()).orElseThrow().kamas().amount();
    }

    private List<Integer> quantitiesOf(PlayerCharacter character) {
        return inventoryRepository.load(character.id()).items().stream().map(Item::quantity).toList();
    }

    private Item give(PlayerCharacter owner, ItemTemplate template, int quantity, ItemEffect... effects) {
        return inventoryRepository.add(owner.id(),
                new ItemDraft(template, quantity, Optional.empty(), List.of(effects)));
    }

    private ShopItem offer(Item item, int quantity, long price) {
        return ((OfferOutcome.Placed) merchants.offer(seller.id(), item.id().value(), quantity, price)).item();
    }

    /** Le vendeur garnit son magasin de pains à 100 kamas, puis se déconnecte en marchand. */
    private ShopItem breadStand(int quantity) {
        Item bread = give(seller, BREAD, quantity);
        merchants.organize(seller.id());
        ShopItem offered = offer(bread, quantity, 100);
        assertThat(merchants.openStand(seller.id())).isInstanceOf(StandOutcome.Accepted.class);
        exchange.leave(seller.id());
        presence.remove(seller.id());
        merchants.showStand(seller.id());
        return offered;
    }

    @Test
    void fillsTheShopFromTheBag() {
        Item bread = give(seller, BREAD, 10);
        assertThat(merchants.offer(seller.id(), bread.id().value(), 1, 5)).as("shop still closed")
                .isInstanceOf(OfferOutcome.Refused.class);
        assertThat(merchants.organize(seller.id())).contains(new Shop(List.of()));
        assertThat(merchants.organize(seller.id())).as("already open").isEmpty();

        ShopItem offered = offer(bread, 4, 5);
        assertThat(quantitiesOf(seller)).containsExactly(6);
        ShopItem stacked = offer(bread, 1, 7);
        assertThat(stacked.item().id()).isEqualTo(offered.item().id());
        assertThat(stacked.item().quantity()).isEqualTo(5);
        assertThat(stacked.unitPrice()).as("the whole stack takes the new price").isEqualTo(7);
        assertThat(offer(stacked.item(), 0, 9).unitPrice()).isEqualTo(9);

        assertThat(merchants.offer(seller.id(), bread.id().value(), 6, 5)).isInstanceOf(OfferOutcome.Refused.class);
        assertThat(merchants.offer(seller.id(), bread.id().value(), -1, 5)).isInstanceOf(OfferOutcome.Refused.class);
        assertThat(merchants.offer(seller.id(), bread.id().value(), 1, 0)).isInstanceOf(OfferOutcome.Refused.class);
        assertThat(merchants.offer(seller.id(), bread.id().value(), 1, Long.MAX_VALUE))
                .isInstanceOf(OfferOutcome.Refused.class);

        assertThat(merchants.withdraw(seller.id(), stacked.item().id().value(), 2))
                .isInstanceOfSatisfying(WithdrawalOutcome.Withdrawn.class, withdrawn ->
                        assertThat(withdrawn.remaining().orElseThrow().item().quantity()).isEqualTo(3));
        assertThat(merchants.withdraw(seller.id(), stacked.item().id().value(), 50))
                .isEqualTo(new WithdrawalOutcome.Withdrawn(Optional.empty()));
        assertThat(merchants.withdraw(seller.id(), stacked.item().id().value(), 1))
                .isEqualTo(new WithdrawalOutcome.UnknownItem());
        assertThat(quantitiesOf(seller)).containsExactly(10);
        exchange.leave(seller.id());
        assertThat(merchants.withdraw(seller.id(), 1, 1)).isEqualTo(new WithdrawalOutcome.NotOrganizing());
    }

    @Test
    void theShopHoldsALimitedNumberOfItems() {
        merchants.organize(seller.id());
        for (int i = 1; i <= Shop.MAX_ITEMS; i++) {
            offer(give(seller, HAT, 1, ItemEffect.fixed(125, i)), 1, 10);
        }
        Item last = give(seller, BREAD, 1);
        assertThat(merchants.offer(seller.id(), last.id().value(), 1, 10)).isInstanceOf(OfferOutcome.Full.class);
        assertThat(quantitiesOf(seller)).containsExactly(1);
    }

    @Test
    void merchantModeCostsAThousandthOfTheShop() {
        assertThat(merchants.quote(seller.id())).isEqualTo(new StandOutcome.Refused(StandRefusal.NOTHING_TO_SELL));
        Item bread = give(seller, BREAD, 20);
        merchants.organize(seller.id());
        offer(bread, 20, 100);

        assertThat(merchants.quote(seller.id())).isEqualTo(new StandOutcome.Accepted(2_000, 2));
        assertThat(kamasOf(seller)).isEqualTo(1_000);
        assertThat(merchants.openStand(seller.id())).isEqualTo(new StandOutcome.Accepted(2_000, 2));
        assertThat(kamasOf(seller)).isEqualTo(998);
        assertThat(repository.standOf(seller.id()).orElseThrow().position()).isEqualTo(new MapPosition(MARKET, 100));
    }

    @Test
    void merchantModeNeedsAFreeCellRoomAndTheTax() {
        Item bread = give(seller, BREAD, 1);
        merchants.organize(seller.id());
        ShopItem offered = offer(bread, 1, 1_000_000_000);
        assertThat(merchants.openStand(seller.id())).isEqualTo(new StandOutcome.Refused(StandRefusal.TAX_TOO_HIGH));
        offer(offered.item(), 0, 10);

        repository.openStand(new MerchantStand(buyer.id(), new MapPosition(MARKET, 100), Orientation.SOUTH_EAST));
        assertThat(merchants.quote(seller.id())).isEqualTo(new StandOutcome.Refused(StandRefusal.CELL_TAKEN));
        for (int i = 0; i < MerchantStand.MAX_PER_MAP; i++) {
            repository.openStand(new MerchantStand(new CharacterId(500 + i), new MapPosition(MARKET, 300 + i),
                    Orientation.SOUTH_EAST));
        }
        assertThat(merchants.quote(seller.id())).isEqualTo(new StandOutcome.Refused(StandRefusal.MAP_FULL));
        assertThat(kamasOf(seller)).isEqualTo(1_000);
    }

    @Test
    void othersSeeTheMerchantAndBuyFromHim() {
        ShopItem bread = breadStand(3);
        assertThat(buyerConnection.received()).hasAtLeastOneElementOfType(MapNotification.MerchantAppeared.class);
        assertThat(merchants.merchantsAround(buyer.id())).extracting(MapActor::cellId).containsExactly(100);

        long id = bread.item().id().value();
        assertThat(merchants.buy(buyer.id(), id, 1)).as("stand not open").isFalse();
        assertThat(merchants.visit(buyer.id(), 999)).isEmpty();
        assertThat(merchants.visit(buyer.id(), seller.id().value()).orElseThrow().items()).hasSize(1);
        assertThat(merchants.buy(buyer.id(), id, 4)).as("only three left").isFalse();
        assertThat(merchants.buy(buyer.id(), id, 0)).isFalse();
        assertThat(merchants.buy(buyer.id(), id, 2)).isTrue();

        assertThat(kamasOf(buyer)).isEqualTo(4_800);
        assertThat(quantitiesOf(buyer)).containsExactly(2);
        assertThat(buyerConnection.received()).filteredOn(ExchangeNotification.MerchantShopChanged.class::isInstance)
                .last().satisfies(changed -> assertThat(((ExchangeNotification.MerchantShopChanged) changed).shop()
                        .items().getFirst().item().quantity()).isEqualTo(1));

        assertThat(merchants.buy(buyer.id(), id, 1)).isTrue();
        assertThat(repository.standOf(seller.id())).as("nothing left to sell").isEmpty();
        assertThat(buyerConnection.received()).contains(new ExchangeNotification.ExchangeClosed(false),
                new MapNotification.PlayerDisappeared(seller.id()));
    }

    @Test
    void buyingNeedsTheKamas() {
        ShopItem bread = breadStand(100);
        merchants.visit(buyer.id(), seller.id().value());
        assertThat(merchants.buy(buyer.id(), bread.item().id().value(), 51)).isFalse();
        assertThat(kamasOf(buyer)).isEqualTo(5_000);
        assertThat(quantitiesOf(buyer)).isEmpty();
    }

    @Test
    void theMerchantFindsHisKamasWhenHeComesBack() {
        ShopItem bread = breadStand(3);
        merchants.visit(buyer.id(), seller.id().value());
        merchants.buy(buyer.id(), bread.item().id().value(), 2);
        buyerConnection.received().clear();

        merchants.closeStand(seller.id());
        assertThat(buyerConnection.received()).containsExactly(new ExchangeNotification.ExchangeClosed(false),
                new MapNotification.PlayerDisappeared(seller.id()));
        assertThat(merchants.merchantsAround(buyer.id())).isEmpty();
        enterGame.enterGame(characters.findById(seller.id()).orElseThrow(), sellerConnection);
        merchants.collectEarnings(seller.id());
        merchants.collectEarnings(seller.id());

        assertThat(kamasOf(seller)).as("one kama of tax").isEqualTo(999 + 200);
        assertThat(sellerConnection.received()).contains(new ItemNotification.KamasReceived(200));
        assertThat(merchants.organize(seller.id()).orElseThrow().items()).as("the unsold bread stays in the shop")
                .singleElement().extracting(found -> found.item().quantity()).isEqualTo(1);
    }
}
