package fr.emu129.application.service.house;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.SplittableRandom;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryAccountRepository;
import fr.emu129.application.fake.InMemoryBankRepository;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryGuildRepository;
import fr.emu129.application.fake.InMemoryHouseChests;
import fr.emu129.application.fake.InMemoryHouses;
import fr.emu129.application.fake.InMemoryInteractiveObjects;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryItemTemplates;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryMonsterRepository;
import fr.emu129.application.fake.InMemoryNpcRepository;
import fr.emu129.application.fake.InMemoryOwnedHouses;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemoryTeleporters;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.SceneryMaps;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.exchange.BankOpening;
import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.ExchangeNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.HouseEvent;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.service.character.Lives;
import fr.emu129.application.service.exchange.ExchangeService;
import fr.emu129.application.service.exchange.HouseChests;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.game.TeleportService;
import fr.emu129.application.service.guild.GuildDirectory;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.world.Scenery;
import fr.emu129.domain.account.AccountDraft;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.PasswordHash;
import fr.emu129.domain.account.SecretChallenge;
import fr.emu129.domain.account.Username;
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
import fr.emu129.domain.house.House;
import fr.emu129.domain.house.HouseSale;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.HouseDoor;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPopulator;
import fr.emu129.domain.world.Skill;

/** Une rue avec deux maisons à vendre et une qui ne l'est pas, et trois joueurs de comptes différents. */
class HouseServiceTest {

    private static final int STREET = 30;
    private static final int HALL = 1524;
    private static final int CELLAR = 1525;
    private static final int OTHER_HALL = 1600;
    private static final int TAVERN = 1700;
    private static final int HOUSE = 68;
    private static final int OTHER_HOUSE = 69;
    private static final int PUBLIC_HOUSE = 70;
    private static final int DOOR = 309;
    private static final int OTHER_DOOR = 310;
    private static final int PUBLIC_DOOR = 311;
    private static final int CHEST = 200;
    private static final int SECOND_CHEST = 201;
    private static final int INSIDE = 370;
    private static final long PRICE = 100_000;
    private static final String CODE = "12______";
    private static final ItemTemplate HAT = new ItemTemplate(8243, "Coiffe du Bouftou", 16, ItemSuperType.HAT, 1, 5,
            1000, List.of());

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryAccountRepository accounts = new InMemoryAccountRepository();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final RecordingEventPublisher events = new RecordingEventPublisher();
    private final Inventories inventories = new Inventories(new InMemoryInventoryRepository(), characters, presence,
            new FixedExperience(), new Lives(characters, presence, new TestClock()));
    private final InMemoryBankRepository banks = new InMemoryBankRepository();
    private final ExchangeService exchanges = new ExchangeService(presence, maps,
            new MapPopulations(new InMemoryNpcRepository(), new InMemoryMonsterRepository(),
                    new InMemoryTeleporters(), new MapPopulator(new SplittableRandom(1))),
            new InMemoryItemTemplates().save(HAT), inventories, banks, new SplittableRandom(7));
    private final EnterGameService enterGame = new EnterGameService(maps, inventories, presence, events, characters,
            new MapPosition(STREET, 100));
    private final InMemoryHouses houses = new InMemoryHouses()
            .house(new House(HOUSE, PRICE), HALL, CELLAR)
            .house(new House(OTHER_HOUSE, PRICE), OTHER_HALL)
            .house(new House(PUBLIC_HOUSE, 0), TAVERN)
            .door(door(DOOR, HOUSE, HALL)).door(door(OTHER_DOOR, OTHER_HOUSE, OTHER_HALL))
            .door(door(PUBLIC_DOOR, PUBLIC_HOUSE, TAVERN));
    private final InMemoryOwnedHouses owned = new InMemoryOwnedHouses();
    private final InMemoryHouseChests chests = new InMemoryHouseChests();
    private final TeleportService teleport = new TeleportService(presence, maps, characters, events);
    private final HouseService service = service();
    private final Map<PlayerCharacter, RecordingConnection> connections = new HashMap<>();
    private PlayerCharacter owner;
    private PlayerCharacter visitor;
    private PlayerCharacter stranger;

    private static HouseDoor door(int cellId, int houseId, int insideMapId) {
        return new HouseDoor(new MapPosition(STREET, cellId), houseId,
                Optional.of(new MapPosition(insideMapId, INSIDE)));
    }

    private HouseService service() {
        InMemoryInteractiveObjects objects = new InMemoryInteractiveObjects().graphic(6700, 70).graphic(7350, 85);
        for (int skill : List.of(81, 84, 97, 98, 100, 108)) {
            objects.skill(new Skill(skill, 70, Skill.BASIC_JOB_ID));
        }
        for (int skill : List.of(104, 105, 106)) {
            objects.skill(new Skill(skill, 85, Skill.BASIC_JOB_ID));
        }
        return new HouseService(presence, accounts, houses, owned, chests,
                new HouseChests(exchanges, chests, inventories), new Scenery(maps, objects), teleport,
                new GuildDirectory(new InMemoryGuildRepository(), characters, new FixedExperience(), 1));
    }

    @BeforeEach
    void openTheStreet() {
        maps.saveAll(List.of(map(STREET, 6700, DOOR, OTHER_DOOR, PUBLIC_DOOR), map(HALL, 7350, CHEST, SECOND_CHEST),
                map(CELLAR, 7350, CHEST), map(OTHER_HALL, 7350, CHEST), map(TAVERN, 7350, CHEST)));
        owner = enter("Proprio", 500_000);
        visitor = enter("Visiteur", 300_000);
        stranger = enter("Etranger", 50);
        connections.values().forEach(connection -> connection.received().clear());
    }

    private static GameMap map(int id, int gfxId, int... objectCells) {
        StringBuilder cells = new StringBuilder("HhGaeaaaaa".repeat(479));
        for (int cell : objectCells) {
            SceneryMaps.placeObject(cells, cell, gfxId);
        }
        return new GameMap(id, "v", "", 15, 17, MapCoordinates.UNKNOWN, cells.toString());
    }

    /** Un personnage en jeu dans la rue ; le pseudo de son compte est son nom suivi de « -compte ». */
    private PlayerCharacter enter(String name, long kamas) {
        AccountId account = accounts.add(new AccountDraft(new Username(name.toLowerCase()), new PasswordHash("hash"),
                name + "-compte", new SecretChallenge("Qui ?", "moi"), 0)).id();
        PlayerCharacter character = characters.add(new CharacterDraft(account, new CharacterName(name), Breed.IOP,
                Gender.MALE, new Level(20), new Progress(0, 0, 0), Colors.DEFAULT, new Kamas(kamas),
                new MapPosition(STREET, 100)));
        RecordingConnection connection = new RecordingConnection();
        connections.put(character, connection);
        enterGame.enterGame(character, connection);
        return character;
    }

    /** Les nouvelles des maisons reçues depuis la dernière fois. */
    private List<HouseEvent> newsOf(PlayerCharacter character) {
        List<GameNotification> received = connections.get(character).received();
        List<HouseEvent> news = received.stream().filter(CharacterNotification.HouseChanged.class::isInstance)
                .map(notification -> ((CharacterNotification.HouseChanged) notification).event()).toList();
        received.clear();
        return news;
    }

    private int mapOf(PlayerCharacter character) {
        return presence.find(character.id()).orElseThrow().mapId();
    }

    private long kamasOf(PlayerCharacter character) {
        return inventories.kamasOf(character.id()).orElseThrow().amount();
    }

    private void buy(PlayerCharacter buyer, int doorCell, long price) {
        service.use(buyer.id(), doorCell, HouseService.BUY);
        service.buy(buyer.id(), price);
    }

    private void putOnSale(PlayerCharacter seller, long price) {
        service.use(seller.id(), DOOR, HouseService.SELL);
        service.setPrice(seller.id(), price);
    }

    /** L'{@code owner} possède la maison et se tient dans l'entrée. */
    private void settleOwnerAtHome() {
        buy(owner, DOOR, PRICE);
        service.use(owner.id(), DOOR, HouseService.ENTER);
        newsOf(owner);
        newsOf(visitor);
        newsOf(stranger);
    }

    private void lockDoor(String code) {
        service.useIndoors(owner.id(), HouseService.LOCK_DOOR);
        service.enterCode(owner.id(), code);
    }

    private Item give(PlayerCharacter character, int quantity) {
        inventories.give(character.id(), HAT, quantity, List.of(ItemEffect.fixed(125, 12)));
        return inventories.of(character.id()).items().getFirst();
    }

    // ------------------------------------------------------------------ achat et vente

    @Test
    void signsTellWhoOwnsTheHousesOfTheStreet() {
        assertThat(service.signsAround(visitor.id())).containsExactly(
                new HouseEvent.SignShown(HOUSE, Optional.empty(), true, Optional.empty()),
                new HouseEvent.SignShown(OTHER_HOUSE, Optional.empty(), true, Optional.empty()),
                new HouseEvent.SignShown(PUBLIC_HOUSE, Optional.empty(), false, Optional.empty()));

        buy(owner, DOOR, PRICE);

        assertThat(service.signsAround(visitor.id()))
                .contains(new HouseEvent.SignShown(HOUSE, Optional.of("Proprio-compte"), false, Optional.empty()));
    }

    @Test
    void anAbandonedHouseIsBoughtAtItsDoor() {
        service.use(owner.id(), DOOR, HouseService.BUY);
        assertThat(newsOf(owner)).containsExactly(new HouseEvent.SaleWindowOpened(HOUSE, PRICE));

        service.buy(owner.id(), PRICE);

        HouseEvent sign = new HouseEvent.SignShown(HOUSE, Optional.of("Proprio-compte"), false, Optional.empty());
        assertThat(newsOf(owner)).containsExactly(new HouseEvent.SaleWindowClosed(),
                new HouseEvent.HouseBought(HOUSE, PRICE), new HouseEvent.HouseOwned(HOUSE, false, false), sign);
        assertThat(newsOf(visitor)).as("the neighbours read the new sign").containsExactly(sign);
        assertThat(kamasOf(owner)).isEqualTo(400_000);
        assertThat(service.estateOf(owner.accountId()))
                .containsExactly(new HouseEvent.HouseOwned(HOUSE, false, false));
    }

    @Test
    void aHouseIsNotBoughtTwiceNorWithoutEnoughKamas() {
        service.use(visitor.id(), DOOR, HouseService.BUY);
        buy(owner, DOOR, PRICE);
        newsOf(visitor);

        service.buy(visitor.id(), PRICE);
        assertThat(newsOf(visitor)).contains(new HouseEvent.NoLongerForSale());
        assertThat(kamasOf(visitor)).isEqualTo(300_000);

        buy(stranger, OTHER_DOOR, PRICE);
        assertThat(newsOf(stranger)).contains(new HouseEvent.NotEnoughKamas());
        assertThat(owned.find(OTHER_HOUSE)).isEmpty();

        buy(owner, OTHER_DOOR, PRICE);
        assertThat(newsOf(owner)).contains(new HouseEvent.HouseLimitReached(1));
        assertThat(kamasOf(owner)).isEqualTo(400_000);
    }

    @Test
    void aHouseEveryoneCrossesIsNeverSold() {
        service.use(owner.id(), PUBLIC_DOOR, HouseService.BUY);
        service.buy(owner.id(), 0);

        assertThat(newsOf(owner)).isEmpty();
        assertThat(owned.find(PUBLIC_HOUSE)).isEmpty();
    }

    @Test
    void theOwnerSetsThenChangesThenWithdrawsThePrice() {
        buy(owner, DOOR, PRICE);
        newsOf(owner);
        newsOf(visitor);

        putOnSale(owner, 250_000);
        assertThat(newsOf(owner)).containsExactly(new HouseEvent.SaleWindowOpened(HOUSE, 0),
                new HouseEvent.SaleWindowClosed(), new HouseEvent.PriceSet(HOUSE, 250_000),
                new HouseEvent.SignShown(HOUSE, Optional.of("Proprio-compte"), true, Optional.empty()));
        assertThat(newsOf(visitor))
                .containsExactly(new HouseEvent.SignShown(HOUSE, Optional.of("Proprio-compte"), true, Optional.empty()));

        service.use(visitor.id(), DOOR, HouseService.BUY);
        assertThat(newsOf(visitor)).containsExactly(new HouseEvent.SaleWindowOpened(HOUSE, 250_000));
        service.use(owner.id(), DOOR, HouseService.CHANGE_PRICE);
        service.setPrice(owner.id(), 200_000);
        newsOf(visitor);
        service.buy(visitor.id(), 250_000);
        assertThat(newsOf(visitor)).as("the price has changed since")
                .contains(new HouseEvent.PriceChanged(200_000));

        newsOf(owner);
        service.use(owner.id(), DOOR, HouseService.CHANGE_PRICE);
        service.setPrice(owner.id(), 0);
        assertThat(newsOf(owner)).contains(new HouseEvent.PriceSet(HOUSE, 0),
                new HouseEvent.SignShown(HOUSE, Optional.of("Proprio-compte"), false, Optional.empty()));
        service.use(visitor.id(), DOOR, HouseService.BUY);
        assertThat(newsOf(visitor)).noneMatch(HouseEvent.SaleWindowOpened.class::isInstance);
    }

    @Test
    void anImpossiblePriceIsRefused() {
        buy(owner, DOOR, PRICE);
        newsOf(owner);

        putOnSale(owner, 1_000_000_001L);

        assertThat(newsOf(owner)).contains(new HouseEvent.PriceRefused(HOUSE, 1_000_000_001L),
                new HouseEvent.HouseOwned(HOUSE, false, false));
        assertThat(owned.find(HOUSE).orElseThrow().forSale()).isFalse();
    }

    @Test
    void onlyTheOwnerSells() {
        buy(owner, DOOR, PRICE);
        newsOf(visitor);

        putOnSale(visitor, 1);

        assertThat(newsOf(visitor)).isEmpty();
        assertThat(owned.find(HOUSE).orElseThrow().forSale()).isFalse();
    }

    @Test
    void theSellerIsPaidAtTheBankWithWhatTheChestsHeld() {
        settleOwnerAtHome();
        Item hat = give(owner, 3);
        service.use(owner.id(), CHEST, HouseService.OPEN_CHEST);
        exchanges.offerItem(owner.id(), hat.id().value(), 3);
        exchanges.offerKamas(owner.id(), 1_000);
        lockDoor(CODE);
        putOnSaleIndoors(200_000);
        newsOf(owner);
        connections.get(owner).received().clear();

        buy(visitor, DOOR, 200_000);

        assertThat(newsOf(owner)).containsExactly(new HouseEvent.DoorLockChanged(HOUSE, false),
                new HouseEvent.ChestLockChanged(new HouseEvent.ChestLock(new MapPosition(HALL, CHEST), false)),
                new HouseEvent.HouseLost(HOUSE),
                new HouseEvent.HouseSold(new HouseSale(200_000, "Visiteur-compte")));
        assertThat(exchanges.openBank(owner.id())).as("the chest was closed first").isInstanceOf(BankOpening.Opened.class);
        assertThat(banks.load(owner.accountId()).kamas()).isEqualTo(new Kamas(201_000));
        assertThat(banks.load(owner.accountId()).items().items()).singleElement().satisfies(stored -> {
            assertThat(stored.quantity()).isEqualTo(3);
            assertThat(stored.effects()).containsExactly(ItemEffect.fixed(125, 12));
        });
        assertThat(chests.findByHouse(HOUSE)).isEmpty();
        assertThat(owned.find(HOUSE).orElseThrow().code().locks()).isFalse();
        assertThat(kamasOf(visitor)).isEqualTo(100_000);
        assertThat(owned.takeSaleNotices(owner.accountId())).isEmpty();
    }

    private void putOnSaleIndoors(long price) {
        service.useIndoors(owner.id(), HouseService.SELL);
        service.setPrice(owner.id(), price);
    }

    @Test
    void anAbsentSellerLearnsTheSaleWhenComingBack() {
        buy(owner, DOOR, PRICE);
        putOnSale(owner, 200_000);
        presence.remove(owner.id());

        buy(visitor, DOOR, 200_000);

        assertThat(banks.load(owner.accountId()).kamas()).isEqualTo(new Kamas(200_000));
        newsOf(owner);
        enterGame.enterGame(owner, connections.get(owner));
        service.welcome(owner.id());
        service.welcome(owner.id());
        assertThat(newsOf(owner)).as("told once")
                .containsExactly(new HouseEvent.HouseSold(new HouseSale(200_000, "Visiteur-compte")));
    }

    // ------------------------------------------------------------------ coffres

    @Test
    void eachChestOfTheHouseKeepsItsOwnContent() {
        settleOwnerAtHome();
        Item hat = give(owner, 2);
        service.use(owner.id(), CHEST, HouseService.OPEN_CHEST);
        exchanges.offerItem(owner.id(), hat.id().value(), 2);
        exchanges.leave(owner.id());

        newsOf(owner);
        service.use(owner.id(), SECOND_CHEST, HouseService.OPEN_CHEST);
        assertThat(newsOf(owner)).singleElement().isInstanceOfSatisfying(HouseEvent.ChestOpened.class,
                opened -> assertThat(opened.content().items().items()).isEmpty());
        exchanges.leave(owner.id());
        newsOf(owner);
        service.use(owner.id(), CHEST, HouseService.OPEN_CHEST);
        assertThat(newsOf(owner)).singleElement().isInstanceOfSatisfying(HouseEvent.ChestOpened.class,
                opened -> assertThat(opened.content().items().carried(HAT.id())).isEqualTo(2));
    }

    @Test
    void twoPlayersCannotTakeTheSameItem() {
        settleOwnerAtHome();
        Item hat = give(owner, 1);
        service.use(owner.id(), CHEST, HouseService.OPEN_CHEST);
        exchanges.offerItem(owner.id(), hat.id().value(), 1);
        service.use(visitor.id(), DOOR, HouseService.ENTER);
        service.use(visitor.id(), CHEST, HouseService.OPEN_CHEST);
        long stored = chests.loadContent(chests.find(new MapPosition(HALL, CHEST)).orElseThrow().id())
                .items().items().getFirst().id().value();
        connections.get(owner).received().clear();

        exchanges.withdrawItem(visitor.id(), stored, 1);
        exchanges.withdrawItem(owner.id(), stored, 1);

        assertThat(inventories.of(visitor.id()).carried(HAT.id())).isEqualTo(1);
        assertThat(inventories.of(owner.id()).carried(HAT.id())).isZero();
        assertThat(connections.get(owner).received()).as("the owner sees it leave")
                .anyMatch(ExchangeNotification.BankItemRemoved.class::isInstance);
    }

    @Test
    void chestsOfAnAbandonedHouseKeepNothing() {
        service.use(visitor.id(), DOOR, HouseService.ENTER);
        service.use(visitor.id(), CHEST, HouseService.OPEN_CHEST);

        assertThat(newsOf(visitor)).containsExactly(new HouseEvent.ChestAbandoned());
        assertThat(chests.findByHouse(HOUSE)).isEmpty();
    }

    // ------------------------------------------------------------------ codes

    @Test
    void aLockedDoorOpensToTheOwnerAndToWhoKnowsItsCode() {
        settleOwnerAtHome();
        service.useIndoors(owner.id(), HouseService.LOCK_DOOR);
        service.enterCode(owner.id(), CODE);
        assertThat(newsOf(owner)).containsExactly(new HouseEvent.CodeRequested(true),
                new HouseEvent.CodeWindowClosed(), new HouseEvent.DoorLockChanged(HOUSE, true),
                new HouseEvent.CodeChanged());

        service.use(visitor.id(), DOOR, HouseService.ENTER);
        service.enterCode(visitor.id(), "21______");
        assertThat(newsOf(visitor))
                .containsExactly(new HouseEvent.CodeRequested(false), new HouseEvent.WrongCode());
        assertThat(mapOf(visitor)).isEqualTo(STREET);
        service.enterCode(visitor.id(), CODE);
        assertThat(newsOf(visitor)).containsExactly(new HouseEvent.CodeWindowClosed());
        assertThat(mapOf(visitor)).isEqualTo(HALL);

        teleport.teleport(owner.id(), STREET, OptionalInt.empty());
        service.use(owner.id(), DOOR, HouseService.ENTER);
        assertThat(mapOf(owner)).isEqualTo(HALL);

        lockDoor("");
        service.use(stranger.id(), DOOR, HouseService.ENTER);
        assertThat(mapOf(stranger)).as("no more code").isEqualTo(HALL);
    }

    @Test
    void aCodeIsOnlyGivenInFrontOfItsDoor() {
        settleOwnerAtHome();
        lockDoor(CODE);
        service.use(visitor.id(), DOOR, HouseService.ENTER);
        teleport.teleport(visitor.id(), OTHER_HALL, OptionalInt.empty());

        service.enterCode(visitor.id(), CODE);

        assertThat(mapOf(visitor)).isEqualTo(OTHER_HALL);
    }

    @Test
    void eachChestHasItsOwnCode() {
        settleOwnerAtHome();
        service.use(owner.id(), CHEST, HouseService.LOCK_CHEST);
        service.enterCode(owner.id(), CODE);
        HouseEvent.ChestLock locked = new HouseEvent.ChestLock(new MapPosition(HALL, CHEST), true);
        assertThat(newsOf(owner)).contains(new HouseEvent.ChestLockChanged(locked), new HouseEvent.CodeChanged());
        assertThat(service.estateOf(owner.accountId()))
                .contains(new HouseEvent.ChestLocksShown(List.of(locked)));

        service.use(visitor.id(), DOOR, HouseService.ENTER);
        service.use(visitor.id(), CHEST, HouseService.OPEN_CHEST);
        service.enterCode(visitor.id(), "");
        assertThat(newsOf(visitor))
                .containsExactly(new HouseEvent.CodeRequested(false), new HouseEvent.WrongCode());
        service.enterCode(visitor.id(), CODE);
        assertThat(newsOf(visitor)).last().isInstanceOf(HouseEvent.ChestOpened.class);
        exchanges.leave(visitor.id());
        service.use(visitor.id(), SECOND_CHEST, HouseService.OPEN_CHEST);
        assertThat(newsOf(visitor)).last().as("the other chest has no code").isInstanceOf(HouseEvent.ChestOpened.class);

        service.use(owner.id(), CHEST, HouseService.OPEN_CHEST);
        assertThat(newsOf(owner)).last().isInstanceOf(HouseEvent.ChestOpened.class);
    }

    @Test
    void onlyTheOwnerChangesCodes() {
        settleOwnerAtHome();
        service.use(visitor.id(), DOOR, HouseService.LOCK_DOOR);
        service.use(visitor.id(), DOOR, HouseService.ENTER);
        service.use(visitor.id(), CHEST, HouseService.LOCK_CHEST);
        service.enterCode(visitor.id(), CODE);

        assertThat(newsOf(visitor)).isEmpty();
        assertThat(owned.find(HOUSE).orElseThrow().code().locks()).isFalse();
        assertThat(chests.findByHouse(HOUSE)).isEmpty();
    }

    // ------------------------------------------------------------------ mettre à la porte

    @Test
    void theOwnerPutsAVisitorOutOfTheHouse() {
        settleOwnerAtHome();
        service.use(visitor.id(), DOOR, HouseService.ENTER);
        service.use(visitor.id(), CHEST, HouseService.OPEN_CHEST);
        connections.get(visitor).received().clear();

        service.kickOut(owner.id(), stranger.id().value());
        service.kickOut(visitor.id(), owner.id().value());
        assertThat(mapOf(owner)).isEqualTo(HALL);
        service.kickOut(owner.id(), visitor.id().value());

        assertThat(mapOf(visitor)).isEqualTo(STREET);
        assertThat(connections.get(visitor).received()).contains(new ExchangeNotification.ExchangeClosed(false),
                new MapNotification.TeleportedAway(visitor.id(), maps.findById(STREET).orElseThrow()),
                new CharacterNotification.HouseChanged(new HouseEvent.KickedOut("Proprio-compte")));
        assertThat(connections.get(stranger).received()).noneMatch(MapNotification.TeleportedAway.class::isInstance);
    }
}
