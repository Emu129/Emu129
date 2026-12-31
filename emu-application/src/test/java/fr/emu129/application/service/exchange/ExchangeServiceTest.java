package fr.emu129.application.service.exchange;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryBankRepository;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryItemTemplates;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryMonsterRepository;
import fr.emu129.application.fake.InMemoryNpcRepository;
import fr.emu129.application.fake.InMemoryOgrineLedger;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemoryTeleporters;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.exchange.BankOpening;
import fr.emu129.application.port.in.exchange.ExchangeUseCase.TradeRequest;
import fr.emu129.application.port.in.exchange.ShopOpening;
import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.ExchangeNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.ItemNotification;
import fr.emu129.application.service.account.ogrine.OgrineTill;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.ogrine.OgrineMovement;
import fr.emu129.domain.account.ogrine.OgrineReason;
import fr.emu129.domain.bank.Bank;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemConditions;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.PetDiet;
import fr.emu129.domain.item.Pets;
import fr.emu129.domain.npc.Npc;
import fr.emu129.domain.npc.NpcBarter;
import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.npc.NpcTemplate;
import fr.emu129.domain.npc.NpcTokenSale;
import fr.emu129.domain.scene.MapPopulator;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;

/** Un marchand d'Astrub, et deux joueurs qui s'échangent des objets. */
class ExchangeServiceTest {

    private static final int ASTRUB = 7411;
    private static final int ELSEWHERE = 7412;
    private static final ItemTemplate BREAD = new ItemTemplate(468, "Pain", 33, ItemSuperType.FOOD, 1, 1, 15,
            List.of());
    private static final ItemTemplate HAT = new ItemTemplate(8243, "Coiffe du Bouftou", 16, ItemSuperType.HAT, 1, 5,
            1000, List.of(new ItemEffect(125, 10, 20)));
    private static final ItemTemplate NOT_SOLD = new ItemTemplate(8244, "Coiffe du Tofu", 16, ItemSuperType.HAT, 1,
            5, 800, List.of());
    private static final ItemTemplate TROPHY = new ItemTemplate(20521, "Trophée", 23, ItemSuperType.DOFUS, 1, 1, 0,
            List.of());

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
    private final InMemoryItemTemplates templates = new InMemoryItemTemplates().sell(100, BREAD, HAT)
            .save(NOT_SOLD).save(TROPHY);
    private final EnterGameService enterGame = new EnterGameService(maps, inventories, presence,
            new RecordingEventPublisher(), characters, new MapPosition(ASTRUB, 311));
    private final InMemoryBankRepository banks = new InMemoryBankRepository();
    private final ExchangeService exchange = new ExchangeService(presence, maps, populations, templates, inventories,
            banks, new SplittableRandom(7));
    private final RecordingConnection buyerConnection = new RecordingConnection();
    private final RecordingConnection friendConnection = new RecordingConnection();
    private final PlayerCharacter buyer;
    private final PlayerCharacter friend;
    private final int merchant;
    private final int mute;

    ExchangeServiceTest() {
        maps.saveAll(List.of(map(ASTRUB), map(ELSEWHERE)));
        npcs.saveTemplates(List.of(
                new NpcTemplate(100, "Marchand", 9048, 100, 100, 0, -1, -1, -1, "0,0,0,0", -1, 0, -1),
                new NpcTemplate(1076, "Doro le Blak", 51, 100, 100, 1, -1, -1, -1, "0,0,0,0", -1, 0, -1),
                new NpcTemplate(297, "Oshimo", 9005, 100, 100, 0, -1, -1, -1, "0,0,0,0", -1, 0, -1),
                new NpcTemplate(101, "Garde", 9048, 100, 100, 0, -1, -1, -1, "0,0,0,0", -1, 0, -1)));
        npcs.saveSpawns(List.of(new NpcSpawn(100, new MapPosition(ASTRUB, 200), Orientation.SOUTH_WEST),
                new NpcSpawn(1076, new MapPosition(ASTRUB, 204), Orientation.SOUTH_WEST),
                new NpcSpawn(297, new MapPosition(ASTRUB, 203), Orientation.SOUTH_WEST),
                new NpcSpawn(101, new MapPosition(ASTRUB, 202), Orientation.SOUTH_WEST)));
        buyer = character("Acheteur", 5_000);
        friend = character("Ami", 300);
        enterGame.enterGame(buyer, buyerConnection);
        enterGame.enterGame(friend, friendConnection);
        List<Npc> population = populations.of(maps.findById(ASTRUB).orElseThrow()).npcs();
        merchant = population.stream().filter(npc -> npc.template().id() == 100).findFirst().orElseThrow().actorId();
        mute = population.stream().filter(npc -> npc.template().id() == 101).findFirst().orElseThrow().actorId();
        buyerConnection.received().clear();
        friendConnection.received().clear();
    }

    private static GameMap map(int id) {
        return new GameMap(id, "v", "", 15, 17, MapCoordinates.UNKNOWN, "HhGaeaaaaa".repeat(479));
    }

    private PlayerCharacter character(String name, long kamas) {
        return characters.add(new CharacterDraft(new AccountId(1), new CharacterName(name), Breed.IOP, Gender.MALE,
                new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, new Kamas(kamas), new MapPosition(ASTRUB, 100)));
    }

    private long kamasOf(PlayerCharacter character) {
        return characters.findById(character.id()).orElseThrow().kamas().amount();
    }

    private List<Item> itemsOf(PlayerCharacter character) {
        return inventoryRepository.load(character.id()).items();
    }

    private Item give(PlayerCharacter owner, ItemTemplate template, int quantity, List<ItemEffect> effects) {
        return inventoryRepository.add(owner.id(), new ItemDraft(template, quantity, Optional.empty(), effects));
    }

    @Test
    void theMerchantShowsWhatHeSells() {
        assertThat(exchange.openShop(buyer.id(), merchant))
                .isEqualTo(new ShopOpening.Opened(merchant, List.of(ShopOpening.Offer.inKamas(BREAD),
                        ShopOpening.Offer.inKamas(HAT))));
        assertThat(exchange.openShop(friend.id(), mute)).isInstanceOf(ShopOpening.Refused.class);
        assertThat(exchange.openShop(friend.id(), -99)).isInstanceOf(ShopOpening.Refused.class);
    }

    @Test
    void buyingCostsThePriceAndGivesFreshItems() {
        exchange.openShop(buyer.id(), merchant);

        assertThat(exchange.buy(buyer.id(), BREAD.id(), 10)).isTrue();
        assertThat(exchange.buy(buyer.id(), BREAD.id(), 5)).isTrue();
        assertThat(exchange.buy(buyer.id(), HAT.id(), 1)).isTrue();

        assertThat(kamasOf(buyer)).isEqualTo(5_000 - 15 * 15 - 1_000);
        assertThat(itemsOf(buyer)).hasSize(2);
        assertThat(itemsOf(buyer).getFirst().quantity()).isEqualTo(15);
        assertThat(itemsOf(buyer).getLast().effects().getFirst().min()).isBetween(10, 20);
        assertThat(buyerConnection.received()).hasAtLeastOneElementOfType(ItemNotification.ItemAdded.class)
                .hasAtLeastOneElementOfType(CharacterNotification.CharacteristicsChanged.class)
                .doesNotHaveAnyElementsOfTypes(ItemNotification.ItemsReceived.class);
    }

    private List<ItemTemplate> offersTo(PlayerCharacter customer) {
        return ((ShopOpening.Opened) exchange.openShop(customer.id(), merchant)).offered().stream()
                .map(ShopOpening.Offer::item).toList();
    }

    @Test
    void aMerchantMayKeepASaleForSomeOfThem() {
        ItemConditions finished = ItemConditions.parse("Qf=20550");
        templates.sellForTokens(100, new NpcTokenSale(TROPHY.id(), NOT_SOLD.id(), 4, finished));
        exchange.checkConditionsWith((player, asked) -> !asked.equals(finished) || player.character().id().equals(friend.id()));

        assertThat(offersTo(buyer)).containsExactly(BREAD, HAT);
        assertThat(offersTo(friend)).containsExactly(BREAD, HAT, TROPHY);
    }

    @Test
    void aMerchantCanAskForTokens() {
        ItemTemplate token = NOT_SOLD;
        templates.sellForTokens(100, new NpcTokenSale(TROPHY.id(), token.id(), 4));
        give(buyer, token, 9, List.of());

        assertThat(exchange.openShop(buyer.id(), merchant)).isEqualTo(new ShopOpening.Opened(merchant,
                List.of(ShopOpening.Offer.inKamas(BREAD), ShopOpening.Offer.inKamas(HAT),
                        new ShopOpening.Offer(TROPHY, 4, OptionalInt.of(token.id())))));
        assertThat(exchange.buy(buyer.id(), TROPHY.id(), 3)).as("nine tokens are not twelve").isFalse();
        assertThat(exchange.buy(buyer.id(), TROPHY.id(), 2)).isTrue();

        assertThat(kamasOf(buyer)).as("kamas are not asked for").isEqualTo(5_000);
        assertThat(itemsOf(buyer)).extracting(item -> item.template().id(), Item::quantity)
                .containsExactlyInAnyOrder(tuple(token.id(), 1), tuple(TROPHY.id(), 2));
    }

    /** EMU129-364 : le chapeau se paie en ogrines, le pain reste en kamas. */
    private InMemoryOgrineLedger sellHatsForOgrines(long balance) {
        InMemoryOgrineLedger ledger = new InMemoryOgrineLedger();
        ledger.record(buyer.accountId(), new OgrineMovement(clock.instant(), balance, OgrineReason.WHEEL, ""));
        exchange.sellForOgrinesWith(new OgrineSales() {
            private final OgrineTill till = new OgrineTill(ledger, Runnable::run, clock);

            @Override
            public OptionalInt priceOf(int npcTemplateId, ItemTemplate item) {
                return npcTemplateId == 100 && item.equals(HAT) ? OptionalInt.of(200) : OptionalInt.empty();
            }

            @Override
            public long balance(AccountId accountId) {
                return till.balance(accountId);
            }

            @Override
            public boolean pay(AccountId accountId, long price, String detail, Runnable delivery) {
                return till.sell(accountId, price, OgrineReason.COSMETIC, detail, delivery);
            }
        });
        return ledger;
    }

    @Test
    void aPlayerSeesTheOgrinesOfTheAccount() {
        sellHatsForOgrines(500);

        exchange.showOgrines(buyer.id());

        assertThat(buyerConnection.received()).containsExactly(new ExchangeNotification.OgrinesChanged(500));
    }

    @Test
    void aMerchantCanAskForTheOgrinesOfTheAccount() {
        InMemoryOgrineLedger ledger = sellHatsForOgrines(500);

        assertThat(exchange.openShop(buyer.id(), merchant)).isEqualTo(new ShopOpening.Opened(merchant,
                List.of(ShopOpening.Offer.inKamas(BREAD), ShopOpening.Offer.inOgrines(HAT, 200))));
        assertThat(buyerConnection.received()).endsWith(new ExchangeNotification.OgrinesChanged(500));

        assertThat(exchange.buy(buyer.id(), HAT.id(), 3)).isFalse();
        assertThat(itemsOf(buyer)).isEmpty();
        assertThat(ledger.balance(buyer.accountId())).isEqualTo(500);
        assertThat(exchange.buy(buyer.id(), HAT.id(), 2)).isTrue();

        assertThat(buyerConnection.received()).endsWith(new ExchangeNotification.OgrinesChanged(100));
        assertThat(ledger.latest(buyer.accountId(), 1).getFirst().detail()).isEqualTo("Coiffe du Bouftou x 2");
        assertThat(kamasOf(buyer)).isEqualTo(5_000);
        assertThat(itemsOf(buyer)).singleElement().satisfies(hat -> {
            assertThat(hat.quantity()).isEqualTo(2);
            assertThat(hat.isAccountBound()).isTrue();
        });
        assertThat(exchange.buy(buyer.id(), BREAD.id(), 1)).as("the bread is still paid in kamas").isTrue();
        assertThat(kamasOf(buyer)).isEqualTo(4_985);
    }

    @Test
    void whatWasPaidInOgrinesOnlyGoesToTheBankOfTheAccount() {
        sellHatsForOgrines(200);
        exchange.openShop(buyer.id(), merchant);
        exchange.buy(buyer.id(), HAT.id(), 1);
        long hat = itemsOf(buyer).getFirst().id().value();

        assertThat(exchange.sell(buyer.id(), hat, 1)).as("a merchant does not take it back").isFalse();
        exchange.leave(buyer.id());

        exchange.openBank(buyer.id());
        exchange.offerItem(buyer.id(), hat, 1);
        assertThat(itemsOf(buyer)).isEmpty();
        long stored = banks.load(buyer.accountId()).items().items().getFirst().id().value();
        exchange.withdrawItem(buyer.id(), stored, 1);
        assertThat(itemsOf(buyer)).singleElement().matches(Item::isAccountBound);
        exchange.transferAll(buyer.id(), false, Set.of(itemsOf(buyer).getFirst().id().value()));
        assertThat(itemsOf(buyer)).isEmpty();
    }

    @Test
    void buyingIsRefusedWithoutEnoughKamasOrOutsideTheShop() {
        assertThat(exchange.buy(buyer.id(), BREAD.id(), 1)).isFalse();
        exchange.openShop(buyer.id(), merchant);

        assertThat(exchange.buy(buyer.id(), HAT.id(), 6)).isFalse();
        assertThat(exchange.buy(buyer.id(), NOT_SOLD.id(), 1)).isFalse();
        assertThat(exchange.buy(buyer.id(), BREAD.id(), 0)).isFalse();
        assertThat(exchange.buy(buyer.id(), BREAD.id(), -3)).isFalse();
        assertThat(kamasOf(buyer)).isEqualTo(5_000);
        assertThat(itemsOf(buyer)).isEmpty();

        exchange.leave(buyer.id());
        assertThat(exchange.buy(buyer.id(), BREAD.id(), 1)).isFalse();
        assertThat(buyerConnection.received()).contains(new ExchangeNotification.ExchangeClosed(false));
    }

    @Test
    void sellingGivesBackATenthOfThePrice() {
        Item hats = give(buyer, NOT_SOLD, 3, List.of());
        Item bread = give(buyer, BREAD, 7, List.of());
        Item worn = inventoryRepository.add(buyer.id(), new ItemDraft(HAT, 1, Optional.of(EquipmentSlot.HAT),
                List.of()));
        exchange.openShop(buyer.id(), merchant);

        assertThat(exchange.sell(buyer.id(), hats.id().value(), 2)).isTrue();
        assertThat(kamasOf(buyer)).isEqualTo(5_000 + 160);
        assertThat(exchange.sell(buyer.id(), bread.id().value(), 50)).isTrue();
        assertThat(kamasOf(buyer)).isEqualTo(5_000 + 160 + 7 * 15 / 10);
        assertThat(exchange.sell(buyer.id(), worn.id().value(), 1)).isFalse();
        assertThat(exchange.sell(buyer.id(), 999, 1)).isFalse();

        assertThat(itemsOf(buyer)).extracting(Item::quantity).containsExactly(1, 1);
    }

    @Test
    void aTradeNeedsBothPlayersOnTheSameMapAndFree() {
        assertThat(exchange.requestTrade(buyer.id(), buyer.id().value())).isEqualTo(TradeRequest.UNKNOWN_TARGET);
        assertThat(exchange.requestTrade(buyer.id(), 12_345)).isEqualTo(TradeRequest.UNKNOWN_TARGET);
        exchange.openShop(friend.id(), merchant);
        assertThat(exchange.requestTrade(buyer.id(), friend.id().value())).isEqualTo(TradeRequest.BUSY);
        exchange.leave(friend.id());

        assertThat(exchange.requestTrade(buyer.id(), friend.id().value())).isEqualTo(TradeRequest.SENT);
        GameNotification requested = new ExchangeNotification.TradeRequested(buyer.id(), friend.id());
        assertThat(buyerConnection.received()).contains(requested);
        assertThat(friendConnection.received()).contains(requested);
        assertThat(exchange.openShop(friend.id(), merchant)).isInstanceOf(ShopOpening.Refused.class);

        exchange.acceptTrade(buyer.id());
        assertThat(buyerConnection.received()).doesNotContain(new ExchangeNotification.TradeOpened());
        exchange.leave(friend.id());
        assertThat(buyerConnection.received()).endsWith(new ExchangeNotification.ExchangeClosed(false));
        assertThat(exchange.requestTrade(friend.id(), buyer.id().value())).isEqualTo(TradeRequest.SENT);
    }

    @Test
    void itemsAndKamasChangeHandsOnceBothAreReady() {
        Item hat = give(buyer, HAT, 1, List.of(ItemEffect.fixed(125, 17)));
        Item bread = give(buyer, BREAD, 10, List.of());
        give(friend, BREAD, 2, List.of());
        exchange.requestTrade(buyer.id(), friend.id().value());
        exchange.acceptTrade(friend.id());
        assertThat(buyerConnection.received()).contains(new ExchangeNotification.TradeOpened());

        exchange.offerItem(buyer.id(), hat.id().value(), 1);
        exchange.offerItem(buyer.id(), bread.id().value(), 4);
        exchange.offerItem(buyer.id(), bread.id().value(), 40);
        exchange.withdrawItem(buyer.id(), bread.id().value(), 3);
        exchange.offerKamas(friend.id(), 1_000_000);
        assertThat(friendConnection.received()).contains(
                new ExchangeNotification.TradeItemChanged(false, hat, 1),
                new ExchangeNotification.TradeItemChanged(false, bread, 7),
                new ExchangeNotification.TradeKamasChanged(true, 300));
        assertThat(buyerConnection.received()).contains(new ExchangeNotification.TradeItemChanged(true, bread, 10),
                new ExchangeNotification.TradeKamasChanged(false, 300));

        exchange.toggleReady(buyer.id());
        exchange.offerKamas(friend.id(), 250);
        assertThat(buyerConnection.received()).endsWith(
                new ExchangeNotification.TradeReadinessChanged(buyer.id(), false),
                new ExchangeNotification.TradeKamasChanged(false, 250));
        exchange.toggleReady(friend.id());
        assertThat(itemsOf(friend)).hasSize(1);
        exchange.toggleReady(buyer.id());

        assertThat(kamasOf(buyer)).isEqualTo(5_250);
        assertThat(kamasOf(friend)).isEqualTo(50);
        assertThat(itemsOf(buyer)).singleElement().satisfies(left -> {
            assertThat(left.template()).isEqualTo(BREAD);
            assertThat(left.quantity()).isEqualTo(3);
        });
        assertThat(itemsOf(friend)).extracting(item -> item.template().id(), Item::quantity, Item::effects)
                .containsExactlyInAnyOrder(tuple(BREAD.id(), 9, List.of()),
                        tuple(HAT.id(), 1, List.of(ItemEffect.fixed(125, 17))));
        assertThat(buyerConnection.received()).endsWith(new ExchangeNotification.ExchangeClosed(true));
        assertThat(friendConnection.received()).endsWith(new ExchangeNotification.ExchangeClosed(true));
        assertThat(exchange.requestTrade(buyer.id(), friend.id().value())).isEqualTo(TradeRequest.SENT);
    }

    @Test
    void aTradeIsCancelledIfSomethingOfferedIsGone() {
        Item hat = give(buyer, HAT, 1, List.of());
        exchange.requestTrade(buyer.id(), friend.id().value());
        exchange.acceptTrade(friend.id());
        exchange.offerItem(buyer.id(), hat.id().value(), 1);
        inventoryRepository.delete(hat.id());

        exchange.toggleReady(buyer.id());
        exchange.toggleReady(friend.id());

        assertThat(itemsOf(friend)).isEmpty();
        assertThat(friendConnection.received()).endsWith(new ExchangeNotification.ExchangeClosed(false));
    }

    @Test
    void wornItemsCannotBeOffered() {
        Item worn = inventoryRepository.add(buyer.id(), new ItemDraft(HAT, 1, Optional.of(EquipmentSlot.HAT),
                List.of()));
        exchange.requestTrade(buyer.id(), friend.id().value());
        exchange.acceptTrade(friend.id());
        exchange.offerItem(buyer.id(), worn.id().value(), 1);

        assertThat(friendConnection.received()).doesNotHaveAnyElementsOfTypes(
                ExchangeNotification.TradeItemChanged.class);
    }

    @Test
    void leavingTheGameCancelsTheTradeForThePartner() {
        exchange.requestTrade(buyer.id(), friend.id().value());
        exchange.acceptTrade(friend.id());
        exchange.leave(buyer.id());

        assertThat(friendConnection.received()).endsWith(new ExchangeNotification.ExchangeClosed(false));
        exchange.toggleReady(friend.id());
        assertThat(friendConnection.received()).doesNotHaveAnyElementsOfTypes(
                ExchangeNotification.TradeReadinessChanged.class);
    }

    // ------------------------------------------------------------------ coffre en banque

    private Bank bankOf(PlayerCharacter character) {
        return banks.load(character.accountId());
    }

    private static void assertOpensEmptyForFree(BankOpening opening) {
        assertThat(opening).isInstanceOfSatisfying(BankOpening.Opened.class, opened -> {
            assertThat(opened.paid()).isZero();
            assertThat(opened.bank().items().items()).isEmpty();
            assertThat(opened.bank().kamas()).isEqualTo(Kamas.ZERO);
        });
    }

    @Test
    void eachConsultationCostsOneKamaPerStoredItem() {
        Item bread = give(buyer, BREAD, 10, List.of());
        Item hat = give(buyer, HAT, 1, List.of(ItemEffect.fixed(125, 17)));
        assertOpensEmptyForFree(exchange.openBank(buyer.id()));
        assertThat(kamasOf(buyer)).isEqualTo(5_000);
        exchange.offerItem(buyer.id(), bread.id().value(), 10);
        exchange.offerItem(buyer.id(), hat.id().value(), 1);
        exchange.leave(buyer.id());

        assertThat(exchange.openBank(buyer.id())).isInstanceOfSatisfying(BankOpening.Opened.class, opened -> {
            assertThat(opened.paid()).isEqualTo(2);
            assertThat(opened.bank().items().items()).extracting(Item::template).containsExactly(BREAD, HAT);
        });
        assertThat(kamasOf(buyer)).isEqualTo(4_998);
    }

    @Test
    void theBankStaysClosedToWhoCannotPay() {
        banks.add(buyer.accountId(), new ItemDraft(BREAD, 5, Optional.empty(), List.of()));
        PlayerCharacter poor = characters.add(new CharacterDraft(buyer.accountId(), new CharacterName("Pauvre"),
                Breed.IOP, Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(ASTRUB, 100)));
        enterGame.enterGame(poor, new RecordingConnection());

        assertThat(exchange.openBank(poor.id())).isEqualTo(new BankOpening.TooExpensive(1));
        exchange.offerKamas(poor.id(), -5);
        assertThat(kamasOf(poor)).isZero();
        assertThat(exchange.requestTrade(poor.id(), buyer.id().value())).isEqualTo(TradeRequest.SENT);
    }

    @Test
    void depositedItemsStackInTheBankAndComeBackWithTheirEffects() {
        Item bread = give(buyer, BREAD, 10, List.of());
        Item hat = give(buyer, HAT, 1, List.of(ItemEffect.fixed(125, 17)));
        Item worn = inventoryRepository.add(buyer.id(), new ItemDraft(NOT_SOLD, 1, Optional.of(EquipmentSlot.HAT),
                List.of()));
        exchange.openBank(buyer.id());

        exchange.offerItem(buyer.id(), bread.id().value(), 4);
        exchange.offerItem(buyer.id(), bread.id().value(), 40);
        exchange.offerItem(buyer.id(), hat.id().value(), 1);
        exchange.offerItem(buyer.id(), worn.id().value(), 1);
        exchange.offerItem(buyer.id(), 999, 1);

        assertThat(itemsOf(buyer)).containsExactly(worn);
        assertThat(bankOf(buyer).items().items()).extracting(Item::template, Item::quantity, Item::effects)
                .containsExactly(tuple(BREAD, 10, List.of()), tuple(HAT, 1, List.of(ItemEffect.fixed(125, 17))));
        Item storedBread = bankOf(buyer).items().items().getFirst();
        Item storedHat = bankOf(buyer).items().items().getLast();
        assertThat(buyerConnection.received()).contains(
                new ItemNotification.ItemQuantityChanged(bread.id(), 6),
                new ItemNotification.ItemRemoved(bread.id()),
                new ExchangeNotification.BankItemChanged(new Item(storedBread.id(), BREAD, 4, Optional.empty(), List.of())),
                new ExchangeNotification.BankItemChanged(storedBread));

        exchange.withdrawItem(buyer.id(), storedBread.id().value(), 3);
        exchange.withdrawItem(buyer.id(), storedHat.id().value(), 5);
        exchange.withdrawItem(buyer.id(), storedBread.id().value(), 0);

        assertThat(bankOf(buyer).items().items()).singleElement().satisfies(left -> {
            assertThat(left.id()).isEqualTo(storedBread.id());
            assertThat(left.quantity()).isEqualTo(7);
        });
        assertThat(itemsOf(buyer)).extracting(item -> item.template().id(), Item::quantity, Item::effects)
                .containsExactlyInAnyOrder(tuple(NOT_SOLD.id(), 1, List.of()), tuple(BREAD.id(), 3, List.of()),
                        tuple(HAT.id(), 1, List.of(ItemEffect.fixed(125, 17))));
        assertThat(buyerConnection.received()).contains(
                new ExchangeNotification.BankItemChanged(new Item(storedBread.id(), BREAD, 7, Optional.empty(), List.of())),
                new ExchangeNotification.BankItemRemoved(storedHat.id()));
    }

    @Test
    void theBagGoesToTheBankAtOnceExceptWornAndFavoriteItems() {
        Item bread = give(buyer, BREAD, 10, List.of());
        Item hat = give(buyer, HAT, 1, List.of(ItemEffect.fixed(125, 17)));
        Item favorite = give(buyer, HAT, 1, List.of(ItemEffect.fixed(Item.FAVORITE_EFFECT, 1)));
        Item worn = inventoryRepository.add(buyer.id(), new ItemDraft(NOT_SOLD, 1, Optional.of(EquipmentSlot.HAT),
                List.of()));
        Set<Long> all = Set.of(bread.id().value(), hat.id().value(), favorite.id().value(), worn.id().value());
        exchange.transferAll(buyer.id(), false, all);
        assertThat(bankOf(buyer).items().items()).as("no bank is open").isEmpty();
        exchange.openBank(buyer.id());

        exchange.transferAll(buyer.id(), true, all);
        assertThat(bankOf(buyer).items().items()).as("nothing is stored yet").isEmpty();

        exchange.offerItem(buyer.id(), bread.id().value(), 1);
        exchange.transferAll(buyer.id(), true, all);
        assertThat(bankOf(buyer).items().items()).singleElement()
                .extracting(Item::template, Item::quantity).containsExactly(BREAD, 10);

        exchange.transferAll(buyer.id(), false, all);
        assertThat(bankOf(buyer).items().items()).extracting(Item::template, Item::effects)
                .containsExactly(tuple(BREAD, List.of()), tuple(HAT, List.of(ItemEffect.fixed(125, 17))));
        assertThat(itemsOf(buyer)).containsExactlyInAnyOrder(favorite, worn);

        exchange.offerItem(buyer.id(), favorite.id().value(), 1);
        assertThat(itemsOf(buyer)).contains(favorite);
        assertThat(buyerConnection.received()).endsWith(new ItemNotification.FavoriteItemKept());
    }

    @Test
    void kamasGoBackAndForthWithoutExceedingEitherSide() {
        exchange.openBank(buyer.id());

        exchange.offerKamas(buyer.id(), 1_000);
        assertThat(kamasOf(buyer)).isEqualTo(4_000);
        assertThat(bankOf(buyer).kamas()).isEqualTo(new Kamas(1_000));
        exchange.offerKamas(buyer.id(), 1_000_000);
        assertThat(kamasOf(buyer)).isZero();
        assertThat(bankOf(buyer).kamas()).isEqualTo(new Kamas(5_000));
        exchange.offerKamas(buyer.id(), -300);
        assertThat(kamasOf(buyer)).isEqualTo(300);
        exchange.offerKamas(buyer.id(), Long.MIN_VALUE);

        assertThat(kamasOf(buyer)).isEqualTo(5_000);
        assertThat(bankOf(buyer).kamas()).isEqualTo(Kamas.ZERO);
        assertThat(buyerConnection.received()).contains(new ExchangeNotification.BankKamasChanged(1_000),
                new ExchangeNotification.BankKamasChanged(5_000), new ExchangeNotification.BankKamasChanged(4_700))
                .endsWith(new ExchangeNotification.BankKamasChanged(0));
    }

    @Test
    void theBankIsSharedByTheAccountAndKeepsItsOwnerBusy() {
        Item bread = give(buyer, BREAD, 10, List.of());
        exchange.openBank(buyer.id());
        exchange.offerItem(buyer.id(), bread.id().value(), 10);
        exchange.offerKamas(buyer.id(), 500);

        assertThat(exchange.openShop(buyer.id(), merchant)).isInstanceOf(ShopOpening.Refused.class);
        assertThat(exchange.openBank(buyer.id())).isInstanceOf(BankOpening.Refused.class);
        assertThat(exchange.requestTrade(friend.id(), buyer.id().value())).isEqualTo(TradeRequest.BUSY);
        exchange.leave(buyer.id());
        assertThat(buyerConnection.received()).endsWith(new ExchangeNotification.ExchangeClosed(false));
        exchange.offerKamas(buyer.id(), -500);
        assertThat(kamasOf(buyer)).isEqualTo(4_500);

        assertThat(exchange.openBank(friend.id())).isInstanceOfSatisfying(BankOpening.Opened.class, opened -> {
            assertThat(opened.bank().kamas()).isEqualTo(new Kamas(500));
            assertThat(opened.bank().items().items()).singleElement().extracting(Item::quantity).isEqualTo(10);
        });
        PlayerCharacter stranger = characters.add(new CharacterDraft(new AccountId(2), new CharacterName("Autre"),
                Breed.IOP, Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(ASTRUB, 100)));
        enterGame.enterGame(stranger, new RecordingConnection());
        assertOpensEmptyForFree(exchange.openBank(stranger.id()));
    }

    @Test
    void anNpcBartersItsGoodsAgainstTheExactPrice() {
        templates.barter(101, new NpcBarter(HAT.id(), 1, Map.of(BREAD.id(), 10)),
                new NpcBarter(NOT_SOLD.id(), 2, Map.of(BREAD.id(), 3, HAT.id(), 1)));
        Item bread = give(buyer, BREAD, 25, List.of());
        assertThat(exchange.openBarter(buyer.id(), merchant)).as("he only sells").isFalse();
        assertThat(exchange.openBarter(buyer.id(), mute)).isTrue();
        assertThat(exchange.openBarter(buyer.id(), mute)).as("already bartering").isFalse();
        buyerConnection.received().clear();

        exchange.offerItem(buyer.id(), bread.id().value(), 19);
        exchange.toggleReady(buyer.id());
        assertThat(buyerConnection.received()).as("not the exact price").containsExactly(
                new ExchangeNotification.TradeItemChanged(true, bread, 19));

        exchange.offerItem(buyer.id(), bread.id().value(), 1);
        Item hats = new Item(new ItemId(HAT.id()), HAT, 2, Optional.empty(), HAT.effects());
        assertThat(buyerConnection.received()).endsWith(new ExchangeNotification.TradeItemChanged(false, hats, 2),
                new ExchangeNotification.BarterReadinessChanged(mute, true));
        exchange.withdrawItem(buyer.id(), bread.id().value(), 5);
        assertThat(buyerConnection.received()).endsWith(new ExchangeNotification.TradeItemChanged(false, hats, 0),
                new ExchangeNotification.BarterReadinessChanged(mute, false));

        exchange.offerItem(buyer.id(), bread.id().value(), 5);
        exchange.toggleReady(buyer.id());
        assertThat(itemsOf(buyer)).extracting(item -> item.template().id(), Item::quantity)
                .containsExactlyInAnyOrder(tuple(BREAD.id(), 5), tuple(HAT.id(), 2));
        assertThat(itemsOf(buyer)).filteredOn(item -> item.template().equals(HAT)).singleElement()
                .satisfies(hat -> assertThat(hat.effects().getFirst().min()).isBetween(10, 20));
        assertThat(buyerConnection.received()).endsWith(new ExchangeNotification.ExchangeClosed(true));
        assertThat(exchange.openShop(buyer.id(), merchant)).as("free again").isInstanceOf(ShopOpening.Opened.class);
    }

    @Test
    void theDearestBarterThatIsPaidWins() {
        templates.barter(101, new NpcBarter(HAT.id(), 1, Map.of(BREAD.id(), 1)),
                new NpcBarter(NOT_SOLD.id(), 1, Map.of(BREAD.id(), 10)));
        Item bread = give(buyer, BREAD, 10, List.of());
        exchange.openBarter(buyer.id(), mute);

        exchange.offerItem(buyer.id(), bread.id().value(), 10);
        exchange.toggleReady(buyer.id());

        assertThat(itemsOf(buyer)).extracting(item -> item.template().id(), Item::quantity)
                .containsExactly(tuple(NOT_SOLD.id(), 1));
    }

    @Test
    void aBarterIsOffWhenTheGoodsAreGone() {
        templates.barter(101, new NpcBarter(HAT.id(), 1, Map.of(BREAD.id(), 10)));
        Item bread = give(buyer, BREAD, 10, List.of());
        exchange.openBarter(buyer.id(), mute);
        exchange.offerItem(buyer.id(), bread.id().value(), 10);
        inventoryRepository.updateQuantity(bread.id(), 4);

        exchange.toggleReady(buyer.id());

        assertThat(itemsOf(buyer)).extracting(item -> item.template().id(), Item::quantity)
                .containsExactly(tuple(BREAD.id(), 4));
        assertThat(buyerConnection.received()).endsWith(new ExchangeNotification.ExchangeClosed(false));
    }

    @Test
    void aGhostAndAPowderBringThePetBack() {
        ItemTemplate pet = new ItemTemplate(2077, "Bwak de Terre", 18, ItemSuperType.PET, 1, 1, 1, List.of());
        ItemTemplate ghostTemplate = new ItemTemplate(7542, "Fantôme", 90, ItemSuperType.OTHER, 1, 1, 1, List.of());
        ItemTemplate powderTemplate = new ItemTemplate(Pets.RESURRECTION_POWDER, "Poudre", 48, ItemSuperType.OTHER, 1,
                1, 1, List.of());
        templates.save(pet, ghostTemplate, powderTemplate);
        Item ghost = give(buyer, ghostTemplate, 1, List.of(ItemEffect.fixed(118, 12),
                ItemEffect.fixed(Pets.LIFE_EFFECT, 0), ItemEffect.fixed(ItemEffect.GHOST_OF, pet.id())));
        Item powder = give(buyer, powderTemplate, 2, List.of());
        Item bread = give(buyer, BREAD, 1, List.of());
        int healer = populations.of(maps.findById(ASTRUB).orElseThrow()).npcs().stream()
                .filter(npc -> npc.template().id() == 1076).findFirst().orElseThrow().actorId();

        assertThat(exchange.openPetResurrection(buyer.id(), merchant)).isFalse();
        assertThat(exchange.openPetResurrection(buyer.id(), healer)).isTrue();
        exchange.offerItem(buyer.id(), bread.id().value(), 1);
        exchange.offerItem(buyer.id(), ghost.id().value(), 1);
        exchange.toggleReady(buyer.id());
        assertThat(itemsOf(buyer)).as("sans poudre, rien ne se passe").contains(ghost);
        exchange.offerItem(buyer.id(), powder.id().value(), 2);
        exchange.toggleReady(buyer.id());

        assertThat(itemsOf(buyer)).extracting(item -> item.template().id(), Item::quantity)
                .containsExactlyInAnyOrder(tuple(pet.id(), 1), tuple(powderTemplate.id(), 1), tuple(BREAD.id(), 1));
        assertThat(itemsOf(buyer)).filteredOn(item -> item.template().equals(pet)).singleElement()
                .satisfies(revived -> assertThat(revived.effects()).containsExactlyInAnyOrder(
                        ItemEffect.fixed(118, 12), ItemEffect.fixed(Pets.LIFE_EFFECT, 1)));
        assertThat(buyerConnection.received()).contains(new ItemNotification.PetResurrectionOpened(healer),
                new ExchangeNotification.ExchangeClosed(true));
        assertThat(exchange.openPetResurrection(buyer.id(), healer)).isTrue();
    }

    @Test
    void theKennelKeepsAPetAgainstACertificate() {
        ItemTemplate certificateTemplate = new ItemTemplate(2098, "Certificat", 77, ItemSuperType.OTHER, 1, 1, 1,
                List.of());
        ItemTemplate pet = new ItemTemplate(2077, "Bwak de Terre", 18, ItemSuperType.PET, 1, 1, 1, List.of())
                .raisedWith(new PetDiet(80, Optional.empty(), OptionalInt.empty(), OptionalInt.of(2098), List.of()));
        templates.save(pet, certificateTemplate);
        Item bwak = give(buyer, pet, 1, List.of(ItemEffect.fixed(118, 42)));
        long before = inventories.kamasOf(buyer.id()).orElseThrow().amount();
        int keeper = populations.of(maps.findById(ASTRUB).orElseThrow()).npcs().stream()
                .filter(npc -> npc.template().id() == 297).findFirst().orElseThrow().actorId();

        assertThat(exchange.openKennel(buyer.id(), merchant)).isFalse();
        assertThat(exchange.openKennel(buyer.id(), keeper)).isTrue();
        exchange.offerItem(buyer.id(), bwak.id().value(), 1);
        exchange.offerKamas(buyer.id(), 79);
        exchange.toggleReady(buyer.id());
        assertThat(itemsOf(buyer)).as("il manque un kama").contains(bwak);
        exchange.offerKamas(buyer.id(), 90);
        exchange.toggleReady(buyer.id());

        assertThat(itemsOf(buyer)).extracting(item -> item.template().id()).containsExactly(2098);
        assertThat(inventories.kamasOf(buyer.id()).orElseThrow().amount()).isEqualTo(before - 80);
        Item certificate = itemsOf(buyer).getFirst();
        assertThat(exchange.openKennel(buyer.id(), keeper)).isTrue();
        exchange.offerKamas(buyer.id(), 1);
        exchange.offerItem(buyer.id(), certificate.id().value(), 1);
        exchange.withdrawItem(buyer.id(), certificate.id().value(), 1);
        exchange.toggleReady(buyer.id());
        assertThat(itemsOf(buyer)).as("certificat repris").contains(certificate);
        exchange.offerItem(buyer.id(), certificate.id().value(), 1);
        exchange.toggleReady(buyer.id());

        assertThat(itemsOf(buyer)).singleElement().satisfies(back -> {
            assertThat(back.template()).isEqualTo(pet);
            assertThat(back.effects()).containsExactly(ItemEffect.fixed(118, 42));
        });
    }

    @Test
    void theBarterOfAPetHealerIsTheResurrection() {
        int healer = populations.of(maps.findById(ASTRUB).orElseThrow()).npcs().stream()
                .filter(npc -> npc.template().id() == 1076).findFirst().orElseThrow().actorId();

        assertThat(exchange.openBarter(buyer.id(), healer)).isTrue();

        assertThat(buyerConnection.received()).containsExactly(new ItemNotification.PetResurrectionOpened(healer));
        assertThat(Pets.resurrectionPowder(297)).as("Oshimo asks for his own powder").isEqualTo(Pets.HEALING_POWDER);
    }
}
