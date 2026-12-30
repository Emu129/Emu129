package fr.emu129.application.service.inventory;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.Set;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedBreeds;
import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryCharacterJobRepository;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryHouses;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryItemTemplates;
import fr.emu129.application.fake.InMemoryJobCatalog;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryOwnedHouses;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemorySpellbookRepository;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.item.InventoryResult;
import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.FightNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.HouseEvent;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.character.Allegiances;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.character.SavePoints;
import fr.emu129.application.service.character.Spellbooks;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.game.TeleportService;
import fr.emu129.application.service.house.Homes;
import fr.emu129.application.service.item.Boosts;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.job.Jobs;
import fr.emu129.application.service.job.SharedCraftPositions;
import fr.emu129.application.service.vitality.Energies;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.application.service.world.Disguises;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Characteristic;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Energy;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.character.Stat;
import fr.emu129.domain.house.House;
import fr.emu129.domain.house.OwnedHouse;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.ItemUse;
import fr.emu129.domain.item.SoulStone;
import fr.emu129.domain.item.UseAction;
import fr.emu129.domain.item.UseRule;
import fr.emu129.domain.world.Appearance;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.HouseDoor;
import fr.emu129.domain.world.MapCapabilities;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.ReadableDocument;

/** Pains, bières, potions, parchemins et fées d'artifice : ce qu'ils font, et quand ils restent dans le sac. */
class ConsumablesTest {

    private static final int MAP = 7411;
    private static final int DUNGEON = 2084;
    private static final int BONTA = 6159;
    private static final int BREAD = 468;
    private static final int BEER = 351;
    private static final int RECALL_POTION = 548;
    private static final int BONTA_POTION = 6965;
    private static final int HOME_POTION = 2542;
    private static final int HOUSE = 68;
    private static final int ENERGY_POTION = 580;
    private static final int WISDOM_SCROLL = 802;
    private static final int EXPERIENCE_SCROLL = 678;
    private static final int SPELL_SCROLL = 718;
    private static final int RANKED_SCROLL = 20600;
    private static final int RANKED_SPELL = 20200;
    private static final int GIFT = 7521;
    private static final int PET = 7518;
    private static final int FIREWORK = 2240;
    private static final int BOOK = 1512;
    private static final ReadableDocument BOOK_DOCUMENT = new ReadableDocument(17, "0707021529",
            OptionalInt.empty());
    private static final int FISH = 1769;
    private static final int HAT = 8243;
    private static final int FLAMICHE = 350;
    private static final int SPELL_POTION = 1217;
    private static final int JOB_POTION = 1587;
    private static final int LUMBERJACK = 2;
    private static final int CANDY = 8952;
    private static final int OTHER_CANDY = 8949;
    private static final int JOB_SCROLL = 695;
    private static final int JOB_MANUAL = 966;
    private static final int JOB_RUNE = 7467;
    private static final int DISGUISE_POTION = 9050;
    private static final int HEALING_POTION = 9898;
    private static final int HIDING_POTION = 9869;
    private static final int STATUE_POTION = 9883;
    private static final int REVEALING_POTION = 9558;
    private static final int TOMB_GFX = 9903;
    private static final int PHOENIX_BLOOD = 1741;
    private static final int SURPRISE = 8335;
    private static final int BWAK_EGG = 1515;
    private static final int MOUNT_WHISTLE = 7799;
    private static final int RALLY_HORN = 20_514;
    private static final int TRAVEL_KEY = 7800;
    private static final int CHAMELEON_POTION = 2;
    private static final int POINTS_SCROLL = 10001;
    private static final int SPELL_POINTS_SCROLL = 10002;
    private static final int PURSE = 10003;

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final Lives lives = new Lives(characters, presence, new TestClock());
    private final RecordingEventPublisher events = new RecordingEventPublisher();
    private final InMemoryInventoryRepository inventoryRepository = new InMemoryInventoryRepository();
    private final FixedExperience experience = new FixedExperience();
    private final Inventories inventories = new Inventories(inventoryRepository, characters, presence, experience,
            lives);
    private final InMemorySpellbookRepository spellbookRepository = new InMemorySpellbookRepository();
    private final Spellbooks spellbooks = new Spellbooks(spellbookRepository, new FixedBreeds());
    private final Progressions progressions = new Progressions(characters, presence, experience, spellbooks,
            inventories);
    private final InMemoryItemTemplates templates = new InMemoryItemTemplates()
            .save(consumable(BREAD, "Pain d'Amakna", 33, new ItemEffect(110, 10, 10)),
                    consumable(BEER, "Bière d'Amakna", 37, new ItemEffect(110, 1, 1)),
                    consumable(RECALL_POTION, "Potion de Rappel", 12, ItemEffect.fixed(600, 0)),
                    consumable(BONTA_POTION, "Potion de cité : Bonta", 12),
                    consumable(HOME_POTION, "Potion de Foyer", 12),
                    consumable(ENERGY_POTION, "Potion Ghetto Raide", 12, new ItemEffect(139, 101, 200)),
                    consumable(WISDOM_SCROLL, "Petit Parchemin de Sagesse", 76, ItemEffect.fixed(124, 1)),
                    consumable(EXPERIENCE_SCROLL, "Parchemin d'Ivoire", 13, new ItemEffect(605, 1000, 1000)),
                    consumable(SPELL_SCROLL, "Parchemin de Sort Flamiche", 75, ItemEffect.fixed(604, 0)),
                    consumable(RANKED_SCROLL, "Parchemin de sort à rangs", 75),
                    consumable(GIFT, "Cadeau Fotome", 87),
                    consumable(PET, "Fotome", 18),
                    consumable(BOOK, "La Légende de Crocoburio", 25),
                    consumable(FIREWORK, "Petite Fée d'Artifice Rouge", 74),
                    consumable(FISH, "Poisson-Tigre fumé ****", 49, new ItemEffect(110, 30, 30),
                            ItemEffect.fixed(124, 1)),
                    consumable(SPELL_POTION, "Potion d'oubli : 'Flamiche'", 43, ItemEffect.fixed(616, FLAMICHE)),
                    consumable(JOB_POTION, "Potion d'oubli de métier : Bûcheron", 44, ItemEffect.fixed(615, LUMBERJACK)),
                    consumable(CANDY, "Shigekax Pomme", 42, ItemEffect.fixed(811, 2), ItemEffect.fixed(176, 10)),
                    consumable(OTHER_CANDY, "Shigekax Banane", 42, ItemEffect.fixed(811, 5), ItemEffect.fixed(124, 20)),
                    consumable(JOB_SCROLL, "Parchemin de Bûcheron", 13), consumable(JOB_MANUAL, "Manuel", 25),
                    consumable(JOB_RUNE, "Rune du Bûcheron", 88),
                    consumable(DISGUISE_POTION, "Potion de déguisement Sram", 14),
                    consumable(HIDING_POTION, "Potion de camouflage total", 14),
                    consumable(STATUE_POTION, "Potion de Tombeflage", 14),
                    consumable(REVEALING_POTION, "Potion de remouflage", 14),
                    consumable(HEALING_POTION, "Potion de soin de masse", 14),
                    consumable(PHOENIX_BLOOD, "Sang de Phénix", 14), consumable(SURPRISE, "Cadeau de Nowel", 89),
                    consumable(BWAK_EGG, "Oeuf de Bwak de feu", 72), consumable(MOUNT_WHISTLE, "Le Saut Sifflard", 94),
                    consumable(TRAVEL_KEY, "Clé de voyage", 84),
                    consumable(CHAMELEON_POTION, "Potion Kraméléhone", 12),
                    new ItemTemplate(HAT, "Coiffe du Bouftou", 16, ItemSuperType.HAT, 1, 5, 1000, List.of()))
            .useActions(BONTA_POTION, new UseAction.Teleport(BONTA, 211))
            .useActions(HOME_POTION, new UseAction.ReturnHome())
            .useActions(SPELL_SCROLL, new UseAction.LearnSpell(FLAMICHE))
            .useActions(RANKED_SCROLL, new UseAction.LearnSpell(RANKED_SPELL, 3))
            .useActions(GIFT, new UseAction.GiveItem(PET, 1))
            .targetables(BREAD, FIREWORK, PHOENIX_BLOOD)
            .useActions(SPELL_POTION, new UseAction.ForgetSpellLevel(FLAMICHE))
            .useActions(JOB_POTION, new UseAction.ForgetJob(LUMBERJACK))
            .useActions(FIREWORK, new UseAction.LaunchFirework(2900, 1))
            .useActions(JOB_SCROLL, new UseAction.GainJobExperience(LUMBERJACK, 30))
            .useActions(JOB_RUNE, new UseAction.ShareCraftPosition(LUMBERJACK))
            .useActions(JOB_MANUAL, new UseAction.LearnJob(LUMBERJACK))
            .useActions(DISGUISE_POTION, new UseAction.Disguise(Breed.SRAM))
            .useActions(HIDING_POTION, new UseAction.Camouflage(Appearance.HIDDEN_GFX, Appearance.End.FIGHT))
            .useActions(STATUE_POTION, new UseAction.Camouflage(TOMB_GFX, Appearance.End.STEP))
            .useActions(REVEALING_POTION, new UseAction.RevealCamouflaged())
            .useActions(HEALING_POTION, new UseAction.HealAllies(50))
            .useActions(PHOENIX_BLOOD, new UseAction.Revive(1000))
            .useActions(SURPRISE, new UseAction.GiveOneOf(Map.of(PET, 1)))
            .useActions(BWAK_EGG, new UseAction.HatchMonster(265, 20))
            .useActions(MOUNT_WHISTLE, new UseAction.CallMount())
            .useActions(RALLY_HORN, new UseAction.RallyParty(50, 300))
            .save(consumable(RALLY_HORN, "Corne de ralliement", 94, ItemEffect.fixed(ItemEffect.BOUND, 0)))
            .useActions(TRAVEL_KEY, new UseAction.Teleport(BONTA, 211, true))
            .useActions(CHAMELEON_POTION, new UseAction.MakeMountChameleon())
            .useActions(BOOK, new UseAction.ReadDocument(BOOK_DOCUMENT))
            .save(consumable(POINTS_SCROLL, "Parchemin de caractéristiques", 76, new ItemEffect(612, 5, 5)),
                    consumable(SPELL_POINTS_SCROLL, "Parchemin de sorts", 76, new ItemEffect(613, 3, 3)),
                    consumable(PURSE, "Bourse de kamas", 12, new ItemEffect(194, 250, 250)));
    private final Jobs jobs = new Jobs(new InMemoryJobCatalog(), new InMemoryCharacterJobRepository(), presence,
            inventories, 1);
    private final Boosts boosts = new Boosts(inventories);
    private final InMemoryHouses houses = new InMemoryHouses().house(new House(HOUSE, 100_000), BONTA)
            .door(new HouseDoor(new MapPosition(MAP, 200), HOUSE, Optional.of(new MapPosition(BONTA, 211))));
    private final InMemoryOwnedHouses ownedHouses = new InMemoryOwnedHouses();
    private final SavePoints savePoints = new SavePoints(characters, new MapPosition(MAP, 311));
    private final Energies energies = new Energies(characters, presence);
    private final Consumables consumables = new Consumables(presence, lives, energies, progressions, spellbooks, jobs,
            inventories, new Gifts(templates, inventories, new SplittableRandom(1)), savePoints,
            new Homes(houses, ownedHouses), new TeleportService(presence, maps, characters, events), maps,
            new SplittableRandom(1));
    private final ManageInventoryService manage = new ManageInventoryService(presence, inventories, templates, consumables);
    private final EnterGameService enterGame = new EnterGameService(maps, inventories, presence, events, characters,
            new MapPosition(MAP, 311));
    private final RecordingConnection connection = new RecordingConnection();
    private final RecordingConnection neighbour = new RecordingConnection();
    private final PlayerCharacter player;
    private final PlayerCharacter other;

    ConsumablesTest() {
        for (int mapId : List.of(MAP, DUNGEON, BONTA)) {
            maps.saveAll(List.of(new GameMap(mapId, "v", "", 15, 17, new MapCoordinates(4, -19, 440),
                    "HhGaeaaaaa".repeat(479))));
        }
        maps.restrict(DUNGEON, new MapCapabilities(14));
        player = character("Gardien", MAP);
        enterGame.enterGame(player, connection, false);
        other = character("Voisin", MAP);
        enterGame.enterGame(other, neighbour, false);
        connection.received().clear();
        neighbour.received().clear();
    }

    private static ItemTemplate consumable(int id, String name, int typeId, ItemEffect... effects) {
        return new ItemTemplate(id, name, typeId, ItemSuperType.CONSUMABLE, 1, 1, 10, List.of(effects));
    }

    private PlayerCharacter character(String name, int mapId) {
        return characters.add(new CharacterDraft(new AccountId(1), new CharacterName(name), Breed.IOP,
                Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(mapId, 100)));
    }

    private Item give(int templateId, int quantity) {
        ItemTemplate template = templates.findById(templateId).orElseThrow();
        inventories.give(player.id(), template, quantity, template.effects());
        connection.received().clear();
        return inventoryRepository.load(player.id()).items().stream()
                .filter(item -> item.template().id() == templateId).findFirst().orElseThrow();
    }

    private int quantityOf(int templateId) {
        return inventoryRepository.load(player.id()).items().stream()
                .filter(item -> item.template().id() == templateId).mapToInt(Item::quantity).sum();
    }

    private PlayerCharacter current() {
        return presence.find(player.id()).orElseThrow().character();
    }

    private InventoryResult use(Item item) {
        return manage.useItem(player.id(), item.id().value());
    }

    @Test
    void aCamouflagedPlayerVanishesForTheOthersOnly() {
        Disguises disguises = new Disguises(presence);
        consumables.camouflageWith(disguises);
        Item potion = give(HIDING_POTION, 2);

        assertThat(use(potion)).isEqualTo(new InventoryResult.Done());
        assertThat(use(potion)).as("already hidden")
                .isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.USELESS));

        assertThat(morphSeenBy(neighbour)).hasValue(Appearance.HIDDEN_GFX);
        assertThat(morphSeenBy(connection)).as("he still sees himself").isEmpty();
        disguises.step(player.id());
        OnlinePlayer walking = presence.find(player.id()).orElseThrow();
        assertThat(walking.appearance().hidden()).as("walking does not reveal him").isTrue();
        assertThat(walking.enteringFight().appearance()).isEqualTo(Appearance.NORMAL);
    }

    @Test
    void aPlayerTakenForATombIsFoundOutAtHisFirstStep() {
        Disguises disguises = new Disguises(presence);
        consumables.camouflageWith(disguises);
        use(give(STATUE_POTION, 1));
        assertThat(morphSeenBy(neighbour)).hasValue(TOMB_GFX);

        disguises.step(player.id());

        assertThat(morphSeenBy(neighbour)).isEmpty();
    }

    @Test
    void theRevealingPotionShowsEveryHiddenPlayerOfTheMap() {
        consumables.camouflageWith(new Disguises(presence));
        Item potion = give(REVEALING_POTION, 2);
        assertThat(use(potion)).as("nobody hides here")
                .isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.USELESS));
        new Disguises(presence).camouflage(other.id(),
                new UseAction.Camouflage(Appearance.HIDDEN_GFX, Appearance.End.STEP));

        assertThat(use(potion)).isEqualTo(new InventoryResult.Done());

        assertThat(presence.find(other.id()).orElseThrow().appearance()).isEqualTo(Appearance.NORMAL);
        assertThat(quantityOf(REVEALING_POTION)).isEqualTo(1);
    }

    @Test
    void aJobRuneSharesThePositionOfThoseWhoHaveTheJobOnce() {
        SharedCraftPositions positions = new SharedCraftPositions();
        consumables.shareCraftPositionsWith(positions);
        Item rune = give(JOB_RUNE, 2);
        InventoryResult useless = new InventoryResult.Refused(InventoryResult.Reason.USELESS);
        assertThat(use(rune)).as("not his job").isEqualTo(useless);

        jobs.learn(player.id(), LUMBERJACK);
        assertThat(use(rune)).isEqualTo(new InventoryResult.Done());

        assertThat(positions.isShared(player.id(), LUMBERJACK)).isTrue();
        assertThat(use(rune)).as("already shared").isEqualTo(useless);
        assertThat(quantityOf(JOB_RUNE)).isEqualTo(1);
    }

    /** Le dessin que ce client donne en dernier au joueur. */
    private static OptionalInt morphSeenBy(RecordingConnection client) {
        return client.received().stream().filter(MapNotification.AppearanceChanged.class::isInstance)
                .map(MapNotification.AppearanceChanged.class::cast).toList().getLast().actor().appearance().morph();
    }

    @Test
    void breadIsEatenWithTheEatingEmoteSeenByTheWholeMap() {
        Item bread = give(BREAD, 2);
        lives.setLifeLost(player.id(), 20);

        assertThat(use(bread)).isEqualTo(new InventoryResult.Done());

        assertThat(quantityOf(BREAD)).isEqualTo(1);
        assertThat(current().lifeLost()).isEqualTo(10);
        GameNotification eating = new ChatNotification.EmotePlayed(player.id(), OptionalInt.of(ItemUse.EAT_EMOTE));
        assertThat(connection.received()).contains(eating, new CharacterNotification.LifeRestored(10));
        assertThat(neighbour.received()).contains(eating);
    }

    @Test
    void severalLoavesAreEatenAtOnceUntilLifeIsFull() {
        Item bread = give(BREAD, 5);
        lives.setLifeLost(player.id(), 25);

        assertThat(manage.useItems(player.id(), bread.id().value(), OptionalLong.empty(), OptionalInt.empty(), 2))
                .isEqualTo(new InventoryResult.Done());
        assertThat(quantityOf(BREAD)).isEqualTo(3);
        assertThat(current().lifeLost()).isEqualTo(5);

        assertThat(manage.useItems(player.id(), bread.id().value(), OptionalLong.empty(), OptionalInt.empty(), 3))
                .isEqualTo(new InventoryResult.Done());
        assertThat(quantityOf(BREAD)).as("one is enough").isEqualTo(2);
    }

    @Test
    void beerIsDrunkWithTheDrinkingEmote() {
        Item beer = give(BEER, 1);
        lives.setLifeLost(player.id(), 5);

        assertThat(use(beer)).isEqualTo(new InventoryResult.Done());

        assertThat(neighbour.received())
                .contains(new ChatNotification.EmotePlayed(player.id(), OptionalInt.of(ItemUse.DRINK_EMOTE)));
    }

    @Test
    void breadStaysInTheBagWhenLifeIsFull() {
        Item bread = give(BREAD, 1);

        assertThat(use(bread)).isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.USELESS));

        assertThat(quantityOf(BREAD)).isEqualTo(1);
        assertThat(neighbour.received()).isEmpty();
    }

    @Test
    void energyPotionStaysInTheBagWhileEnergyIsFull() {
        Item potion = give(ENERGY_POTION, 1);

        assertThat(use(potion)).isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.USELESS));
        assertThat(quantityOf(ENERGY_POTION)).isEqualTo(1);
    }

    @Test
    void energyPotionGivesBackLostEnergyToTheLiving() {
        Item potion = give(ENERGY_POTION, 2);
        CharacterId owner = energyLeft(Energy.of(5_000));
        assertThat(use(potion)).isEqualTo(new InventoryResult.Done());
        int points = characters.findById(owner).orElseThrow().energy().points();
        assertThat(points).isBetween(5_101, 5_200);
        assertThat(connection.received()).contains(new CharacterNotification.EnergyRestored(points - 5_000));

        energyLeft(Energy.of(0));
        assertThat(use(potion)).isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.USELESS));
        assertThat(quantityOf(ENERGY_POTION)).isEqualTo(1);
    }

    private CharacterId energyLeft(Energy energy) {
        CharacterId owner = characters.all().getFirst().id();
        new Energies(characters, presence).change(owner, energy);
        return owner;
    }

    @Test
    void fishWithALastingBonusIsStillUsefulAtFullLife() {
        Item fish = give(FISH, 1);

        assertThat(use(fish)).isEqualTo(new InventoryResult.Done());

        assertThat(current().baseCharacteristics().get(Characteristic.WISDOM)).isEqualTo(1);
        assertThat(connection.received()).contains(new CharacterNotification.CharacteristicGained(Characteristic.WISDOM, 1))
                .noneMatch(CharacterNotification.LifeRestored.class::isInstance);
    }

    @Test
    void recallPotionBringsBackToTheSavePoint() {
        savePoints.save(player.id(), new MapPosition(BONTA, 211));
        Item potion = give(RECALL_POTION, 1);

        assertThat(use(potion)).isEqualTo(new InventoryResult.Done());

        assertThat(current().position().mapId()).isEqualTo(BONTA);
        assertThat(quantityOf(RECALL_POTION)).isZero();
    }

    @Test
    void recallPotionIsKeptOnAMapForbiddingTeleportation() {
        savePoints.save(player.id(), new MapPosition(BONTA, 211));
        Item potion = give(RECALL_POTION, 1);
        new TeleportService(presence, maps, characters, events).teleport(player.id(), DUNGEON, OptionalInt.empty());
        connection.received().clear();

        assertThat(use(potion)).isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.FORBIDDEN_ON_MAP));

        assertThat(current().position().mapId()).isEqualTo(DUNGEON);
        assertThat(quantityOf(RECALL_POTION)).isEqualTo(1);
        assertThat(connection.received()).contains(new MapNotification.ForbiddenOnMap());
    }

    @Test
    void recallPotionIsKeptWhenAlreadyOnTheSavePointMap() {
        Item potion = give(RECALL_POTION, 1);

        assertThat(use(potion)).isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.USELESS));
        assertThat(quantityOf(RECALL_POTION)).isEqualTo(1);
    }

    @Test
    void cityPotionTeleportsToItsCity() {
        Item potion = give(BONTA_POTION, 1);

        assertThat(use(potion)).isEqualTo(new InventoryResult.Done());

        assertThat(current().position()).isEqualTo(new MapPosition(BONTA, 211));
        assertThat(connection.received()).as("the client loads the map")
                .contains(new MapNotification.TeleportedAway(player.id(), maps.findById(BONTA).orElseThrow()));
    }

    @Test
    void homePotionBringsBackToTheHouse() {
        ownedHouses.save(OwnedHouse.boughtBy(player.accountId(), HOUSE));
        Item potion = give(HOME_POTION, 2);

        assertThat(use(potion)).isEqualTo(new InventoryResult.Done());

        assertThat(current().position()).isEqualTo(new MapPosition(BONTA, 211));
        assertThat(quantityOf(HOME_POTION)).isEqualTo(1);
        assertThat(use(potion)).as("already at home")
                .isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.USELESS));
    }

    @Test
    void homePotionIsKeptWithoutAHouse() {
        Item potion = give(HOME_POTION, 1);

        assertThat(use(potion)).isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.USELESS));

        assertThat(quantityOf(HOME_POTION)).isEqualTo(1);
        assertThat(connection.received())
                .contains(new CharacterNotification.HouseChanged(new HouseEvent.HouseRequired()));
    }

    @Test
    void characteristicScrollAddsBasePointsForGood() {
        Item scroll = give(WISDOM_SCROLL, 1);

        assertThat(use(scroll)).isEqualTo(new InventoryResult.Done());

        assertThat(current().baseCharacteristics().get(Characteristic.WISDOM)).isEqualTo(1);
        assertThat(characters.findById(player.id()).orElseThrow().baseCharacteristics().get(Characteristic.WISDOM))
                .isEqualTo(1);
        assertThat(current().baseCharacteristics().scrolled(Characteristic.WISDOM)).isEqualTo(1);
        assertThat(current().progress().characteristicPoints()).isZero();
    }

    @Test
    void experienceScrollGivesExperience() {
        Item scroll = give(EXPERIENCE_SCROLL, 1);

        assertThat(use(scroll)).isEqualTo(new InventoryResult.Done());

        assertThat(current().progress().experience()).isEqualTo(1000);
        assertThat(connection.received()).contains(new CharacterNotification.ExperienceGained(1000));
    }

    @Test
    void spellScrollTeachesItsSpellOnce() {
        Item scroll = give(SPELL_SCROLL, 2);

        assertThat(use(scroll)).isEqualTo(new InventoryResult.Done());
        assertThat(spellbookRepository.load(player.id()).find(FLAMICHE)).isPresent();
        assertThat(connection.received()).contains(new CharacterNotification.SpellLearned(FLAMICHE));

        assertThat(use(scroll)).isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.USELESS));
        assertThat(quantityOf(SPELL_SCROLL)).isEqualTo(1);
    }

    @Test
    void eachCopyOfARankedScrollRaisesItsSpellUpToItsLastLevel() {
        Item scroll = give(RANKED_SCROLL, 4);

        for (int level = 1; level <= 3; level++) {
            assertThat(use(scroll)).isEqualTo(new InventoryResult.Done());
            assertThat(spellbookRepository.load(player.id()).find(RANKED_SPELL).orElseThrow().level()).isEqualTo(level);
        }
        assertThat(connection.received()).containsOnlyOnce(new CharacterNotification.SpellLearned(RANKED_SPELL))
                .contains(new ChatNotification.Information("Ce parchemin fait passer ton sort au niveau 3."));

        assertThat(use(scroll)).isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.USELESS));
        assertThat(quantityOf(RANKED_SCROLL)).isEqualTo(1);
    }

    @Test
    void giftGivesWhatItHolds() {
        Item gift = give(GIFT, 1);

        assertThat(use(gift)).isEqualTo(new InventoryResult.Done());

        assertThat(quantityOf(GIFT)).isZero();
        assertThat(quantityOf(PET)).isEqualTo(1);
    }

    @Test
    void fireworkIsLaunchedOnTheTargetedCellForEveryone() {
        Item firework = give(FIREWORK, 1);

        assertThat(use(firework)).isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.USELESS));
        assertThat(manage.useItem(player.id(), firework.id().value(), OptionalLong.empty(),
                OptionalInt.of(250)))
                .isEqualTo(new InventoryResult.Done());

        assertThat(neighbour.received()).contains(new MapNotification.FireworkLaunched(player.id(), 250, 2900, 1));
        assertThat(quantityOf(FIREWORK)).isZero();
    }

    @Test
    void aBookOpensOnceAndStaysInTheBag() {
        Item book = give(BOOK, 3);

        assertThat(manage.useItems(player.id(), book.id().value(), OptionalLong.empty(), OptionalInt.empty(), 3))
                .isEqualTo(new InventoryResult.Read());

        assertThat(connection.received()).containsOnlyOnce(new MapNotification.DocumentOpened(BOOK_DOCUMENT));
        assertThat(quantityOf(BOOK)).isEqualTo(3);
    }

    @Test
    void itemsWithoutAnyKnownUseAreNotUsable() {
        Item hat = give(HAT, 1);
        Item pet = give(PET, 1);

        assertThat(use(hat)).isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.NOT_USABLE));
        assertThat(use(pet)).isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.NOT_USABLE));
    }

    @Test
    void nothingIsUsedDuringAFight() {
        Item bread = give(BREAD, 1);
        lives.setLifeLost(player.id(), 20);
        presence.place(presence.find(player.id()).orElseThrow().inFight(true));

        assertThat(use(bread)).isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.NOT_USABLE));
        assertThat(quantityOf(BREAD)).isEqualTo(1);
    }

    @Test
    void aSpellPotionTakesOneLevelAwayAndGivesItsPointsBack() {
        spellbookRepository.save(player.id(), spellbookRepository.load(player.id()).teach(FLAMICHE, 4));
        int before = current().progress().spellPoints();
        Item potion = give(SPELL_POTION, 4);

        assertThat(use(potion)).isEqualTo(new InventoryResult.Done());

        assertThat(spellbookRepository.load(player.id()).find(FLAMICHE).orElseThrow().level()).isEqualTo(3);
        assertThat(current().progress().spellPoints()).as("going from 3 to 4 costs 3").isEqualTo(before + 3);
        assertThat(connection.received()).contains(new CharacterNotification.SpellLevelForgotten(4, 3));

        use(potion);
        use(potion);
        assertThat(use(potion)).as("level 1").isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.USELESS));
        assertThat(quantityOf(SPELL_POTION)).isEqualTo(1);
    }

    @Test
    void aJobPotionForgetsItsJobAndStaysInTheBagOfWhoDoesNotHaveIt() {
        Item potion = give(JOB_POTION, 1);
        assertThat(use(potion)).isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.USELESS));

        jobs.learn(player.id(), LUMBERJACK);
        assertThat(jobs.of(player.id()).find(LUMBERJACK)).isPresent();
        assertThat(use(potion)).isEqualTo(new InventoryResult.Done());

        assertThat(jobs.of(player.id()).find(LUMBERJACK)).isEmpty();
        assertThat(quantityOf(JOB_POTION)).isZero();
    }

    @Test
    void aCandyGivesItsBonusForAFewFights() {
        Item candy = give(CANDY, 3);

        assertThat(use(candy)).isEqualTo(new InventoryResult.Done());

        assertThat(inventories.of(player.id()).carried(CANDY)).isEqualTo(2);
        assertThat(prospectionBonus()).isEqualTo(10);
        boosts.fightFought(player.id());
        assertThat(runningCandy().orElseThrow().effects()).contains(ItemEffect.fixed(811, 1));
        assertThat(prospectionBonus()).isEqualTo(10);
        boosts.fightFought(player.id());
        assertThat(runningCandy()).isEmpty();
        assertThat(prospectionBonus()).isZero();
        assertThat(inventories.of(player.id()).carried(CANDY)).isEqualTo(2);
        boosts.fightFought(player.id());
    }

    @Test
    void anotherCandyReplacesTheRunningOneWhichCannotBeTakenOff() {
        use(give(CANDY, 1));
        Item running = runningCandy().orElseThrow();
        assertThat(manage.moveItem(player.id(), running.id().value(), -1))
                .isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.WRONG_SLOT));
        assertThat(manage.moveItem(player.id(), give(OTHER_CANDY, 1).id().value(), 25))
                .isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.WRONG_SLOT));

        use(give(OTHER_CANDY, 1));

        assertThat(runningCandy().orElseThrow().template().id()).isEqualTo(OTHER_CANDY);
        assertThat(quantityOf(CANDY)).isZero();
        assertThat(prospectionBonus()).isZero();
        assertThat(inventories.of(player.id()).unequipAll()).as("not a piece of equipment").isEmpty();
    }

    @Test
    void breadCanBeGivenToAnotherPlayerOfTheMap() {
        Item bread = give(BREAD, 2);
        lives.setLifeLost(other.id(), 20);
        neighbour.received().clear();

        assertThat(useOn(bread, other.id().value())).isEqualTo(new InventoryResult.Done());

        assertThat(presence.find(other.id()).orElseThrow().character().lifeLost()).isEqualTo(10);
        assertThat(quantityOf(BREAD)).isEqualTo(1);
        assertThat(neighbour.received()).contains(new CharacterNotification.LifeRestored(10));
        assertThat(useOn(bread, 999_999)).as("nobody there")
                .isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.NOT_USABLE));
        presence.place(presence.find(other.id()).orElseThrow().inFight(true));
        assertThat(useOn(bread, other.id().value())).as("fighting")
                .isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.NOT_USABLE));
        assertThat(quantityOf(BREAD)).isEqualTo(1);
    }

    @Test
    void nobodyCanMakeAnotherPlayerForgetHisJob() {
        jobs.learn(other.id(), LUMBERJACK);

        assertThat(useOn(give(JOB_POTION, 1), other.id().value()))
                .isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.NOT_USABLE));

        assertThat(jobs.of(other.id()).find(LUMBERJACK)).isPresent();
    }

    private InventoryResult useOn(Item item, long targetId) {
        return manage.useItem(player.id(), item.id().value(), OptionalLong.of(targetId), OptionalInt.empty());
    }

    private Optional<Item> runningCandy() {
        return inventories.of(player.id()).equippedIn(EquipmentSlot.BOOST);
    }

    private int prospectionBonus() {
        return inventories.of(player.id()).equipmentStats().get(Stat.PROSPECTION);
    }

    @Test
    void jobScrollsAndManualsTeachTheJob() {
        Item scroll = give(JOB_SCROLL, 1);
        assertThat(use(scroll)).as("job not learned").isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.USELESS));

        assertThat(use(give(JOB_MANUAL, 1))).isEqualTo(new InventoryResult.Done());
        assertThat(use(scroll)).isEqualTo(new InventoryResult.Done());

        assertThat(jobs.of(player.id()).find(LUMBERJACK).orElseThrow().experience()).isEqualTo(30);
        assertThat(quantityOf(JOB_SCROLL)).isZero();
    }

    @Test
    void disguiseTakesTheLookOfTheBreedInOnesOwnGender() {
        List<Integer> looks = new ArrayList<>();
        consumables.changeLooksWith((id, gfx) -> looks.add(gfx));

        assertThat(use(give(DISGUISE_POTION, 1))).isEqualTo(new InventoryResult.Done());

        assertThat(looks).containsExactly(Breed.SRAM.skinFor(Gender.MALE));
    }

    @Test
    void healingPotionCaresForEveryAllyOnTheMap() {
        lives.setLifeLost(player.id(), 50);
        lives.setLifeLost(other.id(), 50);

        assertThat(use(give(HEALING_POTION, 1))).isEqualTo(new InventoryResult.Done());

        assertThat(current().lifeLost()).isLessThan(50);
        assertThat(presence.find(other.id()).orElseThrow().character().lifeLost()).isLessThan(50);
    }

    @Test
    void phoenixBloodOnlyWakesGhosts() {
        Item blood = give(PHOENIX_BLOOD, 2);
        OptionalLong target = OptionalLong.of(other.id().value());
        assertThat(manage.useItem(player.id(), blood.id().value(), target, OptionalInt.empty()))
                .isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.USELESS));

        energies.change(other.id(), Energy.of(0).released());
        assertThat(manage.useItem(player.id(), blood.id().value(), target, OptionalInt.empty()))
                .isEqualTo(new InventoryResult.Done());

        assertThat(energies.of(other.id())).isEqualTo(Energy.of(1000));
        assertThat(quantityOf(PHOENIX_BLOOD)).isEqualTo(1);
    }

    @Test
    void phoenixBloodIsNotWastedOnAnEnemy() {
        Allegiances allegiances = new Allegiances(characters, presence, progressions, new TestClock());
        allegiances.join(player.id(), Alignment.BONTA);
        allegiances.join(other.id(), Alignment.BRAKMAR);
        energies.change(other.id(), Energy.of(0).released());
        Item blood = give(PHOENIX_BLOOD, 1);

        assertThat(manage.useItem(player.id(), blood.id().value(), OptionalLong.of(other.id().value()),
                OptionalInt.empty())).isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.USELESS));

        assertThat(connection.received()).contains(new FightNotification.EnemyRevivalRefused());
        assertThat(quantityOf(PHOENIX_BLOOD)).isEqualTo(1);
    }

    @Test
    void surprisesHatchAndCallWhatTheyHold() {
        List<SoulStone.Soul> hatched = new ArrayList<>();
        List<CharacterId> riders = new ArrayList<>();
        consumables.releaseSoulsWith((hatcher, souls) -> hatched.addAll(souls));
        consumables.callMountsWith(riders::add);

        assertThat(use(give(SURPRISE, 1))).isEqualTo(new InventoryResult.Done());
        assertThat(use(give(BWAK_EGG, 1))).isEqualTo(new InventoryResult.Done());
        assertThat(use(give(MOUNT_WHISTLE, 1))).isEqualTo(new InventoryResult.Read());

        assertThat(quantityOf(PET)).isEqualTo(1);
        assertThat(hatched).containsExactly(new SoulStone.Soul(265, 20));
        assertThat(riders).containsExactly(player.id());
        assertThat(quantityOf(MOUNT_WHISTLE)).as("the whistle is kept").isEqualTo(1);
    }

    @Test
    void aHornIsUsedUpOnlyWhenSomeoneComes() {
        Item horn = give(RALLY_HORN, 2);
        assertThat(use(horn)).as("nobody listens yet").isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.USELESS));

        List<CharacterId> party = new ArrayList<>(List.of(player.id()));
        TeleportService teleport = new TeleportService(presence, maps, characters, events);
        consumables.rallyPartiesWith(new PartyRallies(presence, maps, teleport, id -> party, id -> false,
                mapId -> false, new TestClock()));
        assertThat(use(horn)).as("alone").isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.USELESS));
        assertThat(quantityOf(RALLY_HORN)).isEqualTo(2);

        party.add(other.id());
        maps.place(MAP, "Lieu", "Zone", "Continent");
        maps.place(BONTA, "Lieu", "Zone", "Continent");
        teleport.teleport(other.id(), BONTA, OptionalInt.of(100));
        assertThat(use(horn)).isEqualTo(new InventoryResult.Done());
        assertThat(quantityOf(RALLY_HORN)).isEqualTo(1);
        assertThat(presence.find(other.id()).orElseThrow().mapId()).isEqualTo(MAP);

        teleport.teleport(player.id(), DUNGEON, OptionalInt.of(100));
        assertThat(use(horn)).isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.FORBIDDEN_ON_MAP));
    }

    @Test
    void aBoundItemNeverChangesHands() {
        Item horn = give(RALLY_HORN, 1);

        assertThat(inventories.findToHandOver(player.id(), inventories.of(player.id()), horn.id().value())).isEmpty();
    }

    @Test
    void aTravelKeyIsKeptAndTakesItsOwnerThere() {
        assertThat(use(give(TRAVEL_KEY, 1))).isEqualTo(new InventoryResult.Read());

        assertThat(presence.find(player.id()).orElseThrow().mapId()).isEqualTo(BONTA);
        assertThat(quantityOf(TRAVEL_KEY)).isEqualTo(1);
    }

    @Test
    void onlyATravelKeyLeavesIncarnam() {
        maps.place(MAP, "Champs", "Incarnam", "Zone de départ");
        maps.restrict(MAP, new MapCapabilities(14));

        assertThat(use(give(BONTA_POTION, 1)))
                .isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.FORBIDDEN_ON_MAP));
        assertThat(use(give(TRAVEL_KEY, 1))).isEqualTo(new InventoryResult.Read());
        assertThat(current().position().mapId()).isEqualTo(BONTA);
    }

    @Test
    void aTravelKeyStaysShutWhereNoOneTravels() {
        maps.restrict(MAP, new MapCapabilities(14));

        assertThat(use(give(TRAVEL_KEY, 1)))
                .isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.FORBIDDEN_ON_MAP));
    }

    @Test
    void anItemReadInOnePlaceOnlySaysWhyItStaysShut() {
        templates.useRule(GIFT, new UseRule(Set.of(BONTA), "Pas ici.", ""));
        Item gift = give(GIFT, 1);

        assertThat(use(gift)).isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.EXPLAINED));
        assertThat(connection.received()).contains(new ChatNotification.Information("Pas ici."));
        assertThat(quantityOf(GIFT)).isEqualTo(1);

        use(give(TRAVEL_KEY, 1));
        assertThat(use(gift)).isEqualTo(new InventoryResult.Done());
    }

    @Test
    void aScrollThatTeachesNothingMoreSaysSo() {
        templates.useRule(SPELL_SCROLL, new UseRule(Set.of(), "Pas encore.", "Déjà connu."));
        Item scroll = give(SPELL_SCROLL, 2);

        assertThat(use(scroll)).isEqualTo(new InventoryResult.Done());
        assertThat(use(scroll)).isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.EXPLAINED));
        assertThat(connection.received()).contains(new ChatNotification.Information("Déjà connu."));
    }

    @Test
    void aChameleonPotionIsOnlyDrunkForAMountThatLacksTheGene() {
        List<CharacterId> changed = new ArrayList<>();
        consumables.changeMountsWith(id -> changed.isEmpty(), changed::add);
        Item potions = give(CHAMELEON_POTION, 2);

        assertThat(use(potions)).isEqualTo(new InventoryResult.Done());
        assertThat(use(potions)).isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.USELESS));

        assertThat(changed).containsExactly(player.id());
        assertThat(quantityOf(CHAMELEON_POTION)).isEqualTo(1);
    }

    @Test
    void aScrollOfPointsGivesCharacteristicPointsToSpend() {
        Item scroll = give(POINTS_SCROLL, 1);

        assertThat(use(scroll)).isEqualTo(new InventoryResult.Done());

        assertThat(current().progress().characteristicPoints()).isEqualTo(5);
        assertThat(current().progress().spellPoints()).isZero();
        assertThat(characters.findById(player.id()).orElseThrow().progress().characteristicPoints()).isEqualTo(5);
        assertThat(connection.received()).contains(new CharacterNotification.CharacteristicPointsGained(5));
        assertThat(quantityOf(POINTS_SCROLL)).isZero();
    }

    @Test
    void aScrollOfSpellPointsGivesPointsToSpendOnSpells() {
        Item scroll = give(SPELL_POINTS_SCROLL, 2);

        assertThat(use(scroll)).isEqualTo(new InventoryResult.Done());

        assertThat(current().progress().spellPoints()).isEqualTo(3);
        assertThat(current().progress().characteristicPoints()).isZero();
        assertThat(characters.findById(player.id()).orElseThrow().progress().spellPoints()).isEqualTo(3);
        assertThat(connection.received()).contains(new CharacterNotification.SpellPointsGained(3));
        assertThat(quantityOf(SPELL_POINTS_SCROLL)).isEqualTo(1);
    }

    @Test
    void aPurseFillsThePocket() {
        Item purse = give(PURSE, 1);

        assertThat(use(purse)).isEqualTo(new InventoryResult.Done());

        assertThat(current().kamas().amount()).isEqualTo(250);
        assertThat(quantityOf(PURSE)).isZero();
    }
}
