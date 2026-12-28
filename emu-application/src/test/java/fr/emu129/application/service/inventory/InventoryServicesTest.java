package fr.emu129.application.service.inventory;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedBreeds;
import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryCharacterJobRepository;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryCombatData;
import fr.emu129.application.fake.InMemoryEquipmentSetRepository;
import fr.emu129.application.fake.InMemoryHouses;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryItemShortcutRepository;
import fr.emu129.application.fake.InMemoryItemTemplates;
import fr.emu129.application.fake.InMemoryJobCatalog;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryMonsterRepository;
import fr.emu129.application.fake.InMemoryNpcRepository;
import fr.emu129.application.fake.InMemoryOwnedHouses;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemorySpellbookRepository;
import fr.emu129.application.fake.InMemoryTeleporters;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.admin.ConsoleReply.ConsoleLine;
import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.in.item.InventoryResult;
import fr.emu129.application.port.in.item.ManageEquipmentSetsUseCase;
import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.CharacterQuestRepository;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.ItemNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.service.admin.AdminConsoleService;
import fr.emu129.application.service.admin.CombatCommands;
import fr.emu129.application.service.admin.ConsoleCommandRegistry;
import fr.emu129.application.service.admin.FightCommands;
import fr.emu129.application.service.admin.ForgeCommands;
import fr.emu129.application.service.admin.GiftCommands;
import fr.emu129.application.service.admin.LevelCommands;
import fr.emu129.application.service.admin.MapCommands;
import fr.emu129.application.service.admin.TravelCommands;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.character.SavePoints;
import fr.emu129.application.service.character.Spellbooks;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.game.TeleportService;
import fr.emu129.application.service.house.Homes;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.item.ItemShortcutsService;
import fr.emu129.application.service.job.Jobs;
import fr.emu129.application.service.vitality.Energies;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.domain.account.AccountId;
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
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.item.ItemSet;
import fr.emu129.domain.item.ItemShortcut;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.scene.MapPopulator;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPosition;

/** Le maître du jeu se donne des objets, les porte, et les autres le voient. */
class InventoryServicesTest {

    private static final int MAP = 7411;
    private static final int HAT = 8243;
    private static final int OTHER_HAT = 8244;
    private static final int HIGH_LEVEL_HAT = 8245;
    private static final int BREAD = 468;
    /** Objet d'apparat : coiffe sans effet. */
    private static final int CROW_HAT = 10958;
    private static final int SET_CAPE = 2414;
    private static final int SET_RING = 2419;
    private static final int SWORD = 40;
    private static final int LIFE_STEAL_SWORD = 2170;
    /** Coiffe du Bouftou, cape et anneau : +10 force à deux objets, +20 force et +1 PA à trois. */
    private static final ItemSet SET = new ItemSet(1, "Panoplie du Bouftou", List.of(HAT, SET_CAPE, SET_RING),
            Map.of(2, List.of(ItemEffect.fixed(118, 10)),
                    3, List.of(ItemEffect.fixed(118, 20), ItemEffect.fixed(111, 1))));
    /** +10 à +20 vitalité. */
    private static final ItemEffect VITALITY = new ItemEffect(125, 10, 20);

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final TestClock clock = new TestClock();
    private final Lives lives = new Lives(characters, presence, clock);
    private final RecordingEventPublisher events = new RecordingEventPublisher();
    private final InMemoryInventoryRepository inventoryRepository = new InMemoryInventoryRepository();
    private final Inventories inventories = new Inventories(inventoryRepository, characters, presence,
            new FixedExperience(), lives);
    private final InMemoryItemTemplates templates = new InMemoryItemTemplates().save(
            new ItemTemplate(HAT, "Coiffe du Bouftou", 16, ItemSuperType.HAT, 1, 5, 1000, List.of(VITALITY))
                    .inSet(SET),
            new ItemTemplate(SET_CAPE, "Cape du Bouftou", 17, ItemSuperType.CAPE, 1, 5, 1000, List.of()).inSet(SET),
            new ItemTemplate(SET_RING, "Anneau du Bouftou", 9, ItemSuperType.RING, 1, 1, 1000, List.of())
                    .inSet(SET),
            new ItemTemplate(OTHER_HAT, "Coiffe du Tofu", 16, ItemSuperType.HAT, 1, 5, 800, List.of()),
            new ItemTemplate(HIGH_LEVEL_HAT, "Coiffe de Maître", 16, ItemSuperType.HAT, 150, 5, 90000, List.of()),
            new ItemTemplate(BREAD, "Pain", 33, ItemSuperType.FOOD, 1, 1, 15, List.of()),
            new ItemTemplate(SWORD, "Épée de Boisaille", 6, ItemSuperType.WEAPON, 1, 5, 100,
                    List.of(new ItemEffect(100, 10, 20))),
            new ItemTemplate(LIFE_STEAL_SWORD, "Épée de Mercenaire", 6, ItemSuperType.WEAPON, 1, 1, 100,
                    List.of(new ItemEffect(95, 41, 60))),
            new ItemTemplate(CROW_HAT, "Casque du Corbeau Noir", 16, ItemSuperType.HAT, 1, 0, 2900, List.of()))
            .saveSet(SET).cosmetics(CROW_HAT);
    private final EnterGameService enterGame = new EnterGameService(maps, inventories, presence, events, characters,
            new MapPosition(MAP, 311));
    private final InMemorySpellbookRepository spellbookRepository = new InMemorySpellbookRepository();
    private final Spellbooks spellbooks = new Spellbooks(spellbookRepository, new FixedBreeds());
    private final Progressions progressions = new Progressions(characters, presence, new FixedExperience(),
            spellbooks, inventories);
    private final InMemoryCombatData combatData = new InMemoryCombatData();
    private final TravelCommands travel = new TravelCommands(
            new TeleportService(presence, maps, characters, events), maps);
    private final AdminConsoleService console = new AdminConsoleService(presence, travel, new ConsoleCommandRegistry(List.of(
            travel,
            new GiftCommands(new Gifts(templates, inventories, new SplittableRandom(1)), progressions),
            new LevelCommands(progressions),
            new CombatCommands(combatData, new InMemoryMonsterRepository(), progressions, inventories, lives,
                    new Energies(characters, presence)),
            new MapCommands(presence, maps, new MapPopulations(new InMemoryNpcRepository(),
                    new InMemoryMonsterRepository(), new InMemoryTeleporters(), new MapPopulator(new SplittableRandom(1))),
                    new InMemoryNpcRepository(), new InMemoryMonsterRepository(), new SplittableRandom(1)),
            new FightCommands(character -> false))));
    private final AdminConsoleService forgeConsole = new AdminConsoleService(presence, travel, new ConsoleCommandRegistry(List.of(
            travel,
            new GiftCommands(new Gifts(templates, inventories, new SplittableRandom(1)), progressions),
            new LevelCommands(progressions),
            new CombatCommands(combatData, new InMemoryMonsterRepository(), progressions, inventories, lives,
                    new Energies(characters, presence)),
            new MapCommands(presence, maps, new MapPopulations(new InMemoryNpcRepository(),
                    new InMemoryMonsterRepository(), new InMemoryTeleporters(), new MapPopulator(new SplittableRandom(1))),
                    new InMemoryNpcRepository(), new InMemoryMonsterRepository(), new SplittableRandom(1)),
            new FightCommands(character -> false),
            new ForgeCommands(inventories, progressions))));
    private final ManageInventoryService manage = new ManageInventoryService(presence, inventories, templates,
            new Consumables(presence, lives, new Energies(characters, presence), progressions, spellbooks,
                    new Jobs(new InMemoryJobCatalog(), new InMemoryCharacterJobRepository(), presence, inventories, 1),
                    inventories,
                    new Gifts(templates, inventories, new SplittableRandom(1)),
                    new SavePoints(characters, new MapPosition(MAP, 311)),
                    new Homes(new InMemoryHouses(), new InMemoryOwnedHouses()),
                    new TeleportService(presence, maps, characters, events), maps, new SplittableRandom(1)));
    private final EquipmentSetsService equipmentSets = new EquipmentSetsService(new InMemoryEquipmentSetRepository(),
            inventories, presence, new Wearers(CharacterQuestRepository.NONE));
    private final ItemShortcutsService shortcuts = new ItemShortcutsService(new InMemoryItemShortcutRepository(),
            inventories);
    private final RecordingConnection adminConnection = new RecordingConnection();
    private final RecordingConnection neighbour = new RecordingConnection();
    private final PlayerCharacter admin;

    InventoryServicesTest() {
        maps.saveAll(List.of(new GameMap(MAP, "v", "", 15, 17, new MapCoordinates(4, -19, 440),
                "HhGaeaaaaa".repeat(479))));
        admin = character("Gardien");
        enterGame.enterGame(admin, adminConnection, true);
        enterGame.enterGame(character("Voisin"), neighbour, false);
        adminConnection.received().clear();
        neighbour.received().clear();
    }

    private PlayerCharacter character(String name) {
        return characters.add(new CharacterDraft(new AccountId(1), new CharacterName(name), Breed.IOP, Gender.MALE,
                new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO, new MapPosition(MAP, 100)));
    }

    private List<Item> items() {
        return inventoryRepository.load(admin.id()).items();
    }

    @Test
    void anNpcMakesAPlayerWearAnItemOfTheBag() {
        manage.wear(admin.id(), OTHER_HAT);
        assertThat(items()).as("nothing to wear").isEmpty();

        console.execute(admin.id(), "ITEM " + OTHER_HAT);
        manage.wear(admin.id(), OTHER_HAT);
        assertThat(items()).singleElement().satisfies(item ->
                assertThat(item.slot()).contains(EquipmentSlot.HAT));

        manage.wear(admin.id(), OTHER_HAT);
        assertThat(items()).as("already worn").singleElement().satisfies(item ->
                assertThat(item.slot()).contains(EquipmentSlot.HAT));
    }

    @Test
    void usingACosmeticGivesItsLookToTheWornItemUntilItIsDissociated() {
        console.execute(admin.id(), "ITEM 8243 MAX");
        console.execute(admin.id(), "ITEM 10958");
        long hat = items().getFirst().id().value();
        long crow = items().getLast().id().value();
        manage.moveItem(admin.id(), hat, EquipmentSlot.HAT.position());
        neighbour.received().clear();

        assertThat(manage.useItem(admin.id(), crow)).isEqualTo(new InventoryResult.Done());

        assertThat(items()).singleElement().satisfies(item -> {
            assertThat(item.id().value()).isEqualTo(hat);
            assertThat(item.appearance()).hasValue(CROW_HAT);
            assertThat(item.effects()).contains(ItemEffect.fixed(125, 20));
        });
        assertThat(adminConnection.received()).hasAtLeastOneElementOfType(ItemNotification.ItemChanged.class);
        assertThat(neighbour.received()).anySatisfy(notification -> assertThat(notification)
                .isInstanceOfSatisfying(MapNotification.AccessoriesChanged.class, changed ->
                        assertThat(changed.accessories().hat()).hasValue(CROW_HAT)));

        LivingItemsService livingItems = new LivingItemsService(presence, inventories, templates, clock);
        assertThat(livingItems.dissociate(admin.id(), hat)).isEqualTo(new InventoryResult.Done());
        assertThat(livingItems.dissociate(admin.id(), hat)).as("nothing left to dissociate")
                .isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.UNKNOWN_ITEM));

        assertThat(items()).hasSize(2).anySatisfy(item -> {
            assertThat(item.id().value()).isEqualTo(hat);
            assertThat(item.appearance()).isEmpty();
        }).anySatisfy(item -> assertThat(item.template().id()).isEqualTo(CROW_HAT));
    }

    @Test
    void aShortcutKeepsPointingAtItsItemWhateverHappensToIt() {
        console.execute(admin.id(), "ITEM 8243 MAX");
        Item hat = items().getFirst();

        assertThat(shortcuts.add(admin.id(), 3, hat.id().value())).isTrue();
        manage.destroyItem(admin.id(), hat.id().value(), 1);

        assertThat(shortcuts.shortcuts(admin.id())).containsExactly(new ItemShortcut(3, HAT, hat.effects()));
        assertThat(shortcuts.add(admin.id(), 4, hat.id().value())).as("no longer owned").isFalse();
        assertThat(shortcuts.remove(admin.id(), 3)).isTrue();
        assertThat(shortcuts.remove(admin.id(), 3)).as("already empty").isFalse();
        assertThat(shortcuts.shortcuts(admin.id())).isEmpty();
    }

    @Test
    void movingAShortcutSwapsItWithTheOneInTheWay() {
        console.execute(admin.id(), "ITEM 8243 MAX");
        console.execute(admin.id(), "ITEM " + SET_CAPE);
        shortcuts.add(admin.id(), 1, items().getFirst().id().value());
        shortcuts.add(admin.id(), 2, items().getLast().id().value());

        assertThat(shortcuts.move(admin.id(), 1, 2)).isTrue();
        assertThat(shortcuts.shortcuts(admin.id())).extracting(ItemShortcut::templateId)
                .containsExactly(SET_CAPE, HAT);

        assertThat(shortcuts.move(admin.id(), 1, 28)).isTrue();
        assertThat(shortcuts.shortcuts(admin.id())).extracting(ItemShortcut::position).containsExactly(2, 28);
        assertThat(shortcuts.move(admin.id(), 1, 5)).as("empty cell").isFalse();
        assertThat(shortcuts.move(admin.id(), 2, 29)).as("no such cell").isFalse();
        assertThat(shortcuts.add(admin.id(), 0, items().getFirst().id().value())).as("no such cell").isFalse();
    }

    @Test
    void anEquipmentSetIsWornAtOnceAndTheSheetIsSentOnce() {
        console.execute(admin.id(), "ITEM 8243 MAX");
        console.execute(admin.id(), "ITEM " + SET_CAPE);
        long hat = items().getFirst().id().value();
        long cape = items().getLast().id().value();
        manage.moveItem(admin.id(), hat, EquipmentSlot.HAT.position());
        manage.moveItem(admin.id(), cape, EquipmentSlot.CAPE.position());
        assertThat(equipmentSets.edit(admin.id(), 3, 7, "Bouftou")).isTrue();
        console.execute(admin.id(), "ITEM " + OTHER_HAT);
        manage.moveItem(admin.id(), items().getLast().id().value(), EquipmentSlot.HAT.position());
        manage.moveItem(admin.id(), cape, -1);
        adminConnection.received().clear();

        assertThat(equipmentSets.equip(admin.id(), 3))
                .isEqualTo(new ManageEquipmentSetsUseCase.Result.Equipped(List.of()));

        assertThat(items()).filteredOn(Item::isEquipped).extracting(item -> item.template().id())
                .containsExactlyInAnyOrder(HAT, SET_CAPE);
        assertThat(adminConnection.received()).filteredOn(CharacterNotification.CharacteristicsChanged.class::isInstance)
                .hasSize(1);
    }

    @Test
    void anEquipmentSetTellsWhatItCouldNotWear() {
        console.execute(admin.id(), "ITEM 8243 MAX");
        long hat = items().getFirst().id().value();
        manage.moveItem(admin.id(), hat, EquipmentSlot.HAT.position());
        equipmentSets.edit(admin.id(), 0, 1, "Coiffe");
        manage.destroyItem(admin.id(), hat, 1);

        assertThat(equipmentSets.equip(admin.id(), 0))
                .isEqualTo(new ManageEquipmentSetsUseCase.Result.Equipped(List.of(HAT)));
    }

    @Test
    void anEquipmentSetIsRenamedReplacedAndDeleted() {
        console.execute(admin.id(), "ITEM 8243 MAX");
        manage.moveItem(admin.id(), items().getFirst().id().value(), EquipmentSlot.HAT.position());
        assertThat(equipmentSets.saveWorn(admin.id(), 0)).as("not created yet").isFalse();
        equipmentSets.edit(admin.id(), 0, 1, "Coiffe");
        manage.moveItem(admin.id(), items().getFirst().id().value(), -1);

        assertThat(equipmentSets.edit(admin.id(), 0, 2, "Tout nu")).isTrue();
        assertThat(equipmentSets.sets(admin.id())).singleElement().satisfies(set -> {
            assertThat(set.name()).isEqualTo("Tout nu");
            assertThat(set.icon()).isEqualTo(2);
            assertThat(set.pieces()).as("renaming keeps the items").hasSize(1);
        });
        assertThat(equipmentSets.saveWorn(admin.id(), 0)).isTrue();
        assertThat(equipmentSets.sets(admin.id()).getFirst().pieces()).isEmpty();
        assertThat(equipmentSets.edit(admin.id(), 0, 2, "a|b|c")).isFalse();

        equipmentSets.delete(admin.id(), 0);
        assertThat(equipmentSets.sets(admin.id())).isEmpty();
    }

    @Test
    void noEquipmentSetIsWornDuringAFight() {
        equipmentSets.edit(admin.id(), 0, 1, "Combat");
        presence.place(presence.find(admin.id()).orElseThrow().inFight(true));

        assertThat(equipmentSets.equip(admin.id(), 0)).isEqualTo(new ManageEquipmentSetsUseCase.Result.Refused(
                ManageEquipmentSetsUseCase.Result.Reason.FIGHTING));
    }

    @Test
    void aCosmeticNeedsSomethingWornInItsSlot() {
        console.execute(admin.id(), "ITEM 10958");
        long crow = items().getFirst().id().value();

        assertThat(manage.useItem(admin.id(), crow))
                .isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.USELESS));
        assertThat(items()).singleElement().extracting(Item::quantity).isEqualTo(1);
        assertThat(adminConnection.received()).hasAtLeastOneElementOfType(ChatNotification.Information.class);
    }

    @Test
    void aCosmeticIsNeverWornInPlaceOfTheWornItem() {
        console.execute(admin.id(), "ITEM 8243 MAX");
        console.execute(admin.id(), "ITEM 10958");
        long hat = items().getFirst().id().value();
        long crow = items().getLast().id().value();
        manage.moveItem(admin.id(), hat, EquipmentSlot.HAT.position());
        adminConnection.received().clear();

        assertThat(manage.moveItem(admin.id(), crow, EquipmentSlot.HAT.position()))
                .isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.WRONG_SLOT));

        assertThat(items()).filteredOn(Item::isEquipped).singleElement()
                .satisfies(item -> assertThat(item.id().value()).isEqualTo(hat));
        assertThat(items()).filteredOn(item -> item.id().value() == crow).singleElement()
                .satisfies(item -> assertThat(item.isEquipped()).isFalse());
        assertThat(adminConnection.received()).hasAtLeastOneElementOfType(ChatNotification.Information.class);
    }

    @Test
    void itemCommandPutsTheItemInTheBag() {
        ConsoleReply reply = console.execute(admin.id(), "ITEM 8243 MAX");

        assertThat(reply.lines()).singleElement().extracting(ConsoleLine::level)
                .isEqualTo(ConsoleReply.Level.SUCCESS);
        assertThat(items()).singleElement().satisfies(item -> {
            assertThat(item.template().id()).isEqualTo(HAT);
            assertThat(item.slot()).isEmpty();
            assertThat(item.effects()).containsExactly(ItemEffect.fixed(125, 20));
        });
        assertThat(adminConnection.received()).hasAtLeastOneElementOfType(ItemNotification.ItemAdded.class)
                .contains(new ItemNotification.ItemsReceived(HAT, 1), new ItemNotification.PodsChanged(5, 1000));
    }

    @Test
    void identicalItemsStackAndRollsStayInTheirRange() {
        console.execute(admin.id(), "item 468 3");
        console.execute(admin.id(), "ITEM 468 2");
        console.execute(admin.id(), "ITEM 8243");

        assertThat(items()).hasSize(2);
        assertThat(items().getFirst().quantity()).isEqualTo(5);
        int vitality = items().getLast().effects().getFirst().min();
        assertThat(vitality).isBetween(10, 20);
    }

    @Test
    void itemsAreGivenByNumberOnly() {
        assertThat(console.execute(admin.id(), "ITEM Coiffe du Bouftou").lines()).singleElement()
                .extracting(ConsoleLine::level).isEqualTo(ConsoleReply.Level.ERROR);
        assertThat(console.execute(admin.id(), "ITEM 8243 coiffe").lines()).singleElement()
                .extracting(ConsoleLine::level).isEqualTo(ConsoleReply.Level.ERROR);
        assertThat(console.execute(admin.id(), "ITEM 99999").lines()).singleElement()
                .extracting(ConsoleLine::level).isEqualTo(ConsoleReply.Level.ERROR);
        assertThat(console.execute(admin.id(), "ITEM").lines()).singleElement()
                .extracting(ConsoleLine::level).isEqualTo(ConsoleReply.Level.ERROR);
        assertThat(items()).isEmpty();
    }

    @Test
    void gameMastersForgeAWornItemWithoutFailingAndBeyondItsMaximum() {
        console.execute(admin.id(), "ITEM 8243 MAX");
        ItemId hat = items().getFirst().id();
        manage.moveItem(admin.id(), hat.value(), EquipmentSlot.HAT.position());
        adminConnection.received().clear();

        assertThat(forgeConsole.execute(admin.id(), "FM COIFFE VITA 50").lines()).singleElement()
                .satisfies(line -> assertThat(line.text()).isEqualTo("Coiffe du Bouftou de Gardien : +50 VITA."));
        assertThat(forgeConsole.execute(admin.id(), "fm coiffe pa 1").lines()).singleElement()
                .satisfies(line -> assertThat(line.text()).contains("+1 PA"));

        assertThat(items().getFirst().id()).isEqualTo(hat);
        assertThat(items().getFirst().slot()).contains(EquipmentSlot.HAT);
        assertThat(items().getFirst().effects()).containsExactly(ItemEffect.fixed(125, 70), ItemEffect.fixed(111, 1));
        assertThat(adminConnection.received()).hasAtLeastOneElementOfType(ItemNotification.ItemChanged.class);
        assertThat(adminConnection.received()).filteredOn(CharacterNotification.CharacteristicsChanged.class::isInstance)
                .last().satisfies(changed -> assertThat(((CharacterNotification.CharacteristicsChanged) changed).sheet()
                        .characteristics().maxLife()).isEqualTo(120));
    }

    @Test
    void gameMastersTurnTheNeutralDamageOfAWornWeaponIntoAnElement() {
        console.execute(admin.id(), "ITEM 40 MAX");
        ItemId sword = items().getFirst().id();
        manage.moveItem(admin.id(), sword.value(), EquipmentSlot.WEAPON.position());

        assertThat(forgeConsole.execute(admin.id(), "FM ARME FEU").lines()).singleElement()
                .satisfies(line -> assertThat(line.text()).contains("feu (85 % gardés)"));
        assertThat(items().getFirst().effects()).containsExactly(new ItemEffect(99, 8, 17));
        assertThat(forgeConsole.execute(admin.id(), "FM ARME EAU").lines()).singleElement()
                .satisfies(line -> assertThat(line.text())
                        .isEqualTo("Épée de Boisaille n'a ni dégâts ni vol de vie neutres à changer."));
    }

    @Test
    void gameMastersTurnTheNeutralLifeStealOfAWornWeaponIntoAnElement() {
        console.execute(admin.id(), "ITEM 2170 MAX");
        manage.moveItem(admin.id(), items().getFirst().id().value(), EquipmentSlot.WEAPON.position());

        assertThat(forgeConsole.execute(admin.id(), "FM ARME FEU").lines()).singleElement()
                .satisfies(line -> assertThat(line.text())
                        .isEqualTo("Épée de Mercenaire de Gardien : effets neutres passés feu (85 % gardés)."));
        assertThat(items().getFirst().effects()).containsExactly(new ItemEffect(94, 34, 51));
    }

    @Test
    void forgeCommandExplainsWhatIsWrong() {
        assertThat(forgeConsole.execute(admin.id(), "FM COIFFE VITA 10").lines()).singleElement()
                .satisfies(line -> assertThat(line.text()).isEqualTo("Gardien ne porte rien sur cet emplacement."));
        assertThat(forgeConsole.execute(admin.id(), "FM TETE VITA 10").lines()).singleElement()
                .satisfies(line -> assertThat(line.text()).startsWith("Emplacement inconnu « TETE »"));
        assertThat(forgeConsole.execute(admin.id(), "FM COIFFE CHARISME 10").lines()).singleElement()
                .satisfies(line -> assertThat(line.text()).startsWith("Caractéristique inconnue « CHARISME »"));
        assertThat(forgeConsole.execute(admin.id(), "FM COIFFE VITA 0").lines()).singleElement()
                .satisfies(line -> assertThat(line.text()).startsWith("Usage : FM <emplacement>"));
        assertThat(forgeConsole.execute(admin.id(), "FM COIFFE VITA 10 Personne").lines()).singleElement()
                .satisfies(line -> assertThat(line.text()).isEqualTo("Aucun personnage nommé Personne."));
    }

    @Test
    void wearingAHatChangesLookAndCharacteristics() {
        console.execute(admin.id(), "ITEM 8243 MAX");
        ItemId hat = items().getFirst().id();
        adminConnection.received().clear();

        assertThat(manage.moveItem(admin.id(), hat.value(), EquipmentSlot.HAT.position()))
                .isEqualTo(new InventoryResult.Done());

        assertThat(items().getFirst().slot()).contains(EquipmentSlot.HAT);
        MapNotification.AccessoriesChanged look = new MapNotification.AccessoriesChanged(admin.id(),
                presence.find(admin.id()).orElseThrow().accessories());
        assertThat(look.accessories().hat()).isEqualTo(OptionalInt.of(HAT));
        assertThat(neighbour.received()).containsExactly(look);
        assertThat(adminConnection.received()).contains(
                new ItemNotification.ItemMoved(hat, Optional.of(EquipmentSlot.HAT)), look);
        assertThat(adminConnection.received()).filteredOn(CharacterNotification.CharacteristicsChanged.class::isInstance)
                .singleElement()
                .satisfies(changed -> assertThat(((CharacterNotification.CharacteristicsChanged) changed).sheet()
                        .characteristics().maxLife()).isEqualTo(70));
        assertThat(presence.find(admin.id()).orElseThrow().toActor().accessories().hat()).hasValue(HAT);
    }

    @Test
    void wearingASetAddsItsBonusAndShowsIt() {
        assertThat(console.execute(admin.id(), "ITEMSET 1 MAX").lines()).singleElement()
                .extracting(ConsoleLine::level).isEqualTo(ConsoleReply.Level.SUCCESS);
        assertThat(items()).extracting(item -> item.template().id()).containsExactly(HAT, SET_CAPE, SET_RING);
        long hat = items().get(0).id().value();
        long cape = items().get(1).id().value();
        long ring = items().get(2).id().value();
        manage.moveItem(admin.id(), hat, EquipmentSlot.HAT.position());
        adminConnection.received().clear();

        manage.moveItem(admin.id(), cape, EquipmentSlot.CAPE.position());
        assertThat(adminConnection.received()).contains(new ItemNotification.ItemSetChanged(1,
                List.of(HAT, SET_CAPE), List.of(ItemEffect.fixed(118, 10))));
        manage.moveItem(admin.id(), ring, EquipmentSlot.LEFT_RING.position());
        assertThat(adminConnection.received()).filteredOn(CharacterNotification.CharacteristicsChanged.class::isInstance)
                .last().satisfies(changed -> assertThat(((CharacterNotification.CharacteristicsChanged) changed).sheet()
                        .characteristics().actionPoints()).isEqualTo(7));

        adminConnection.received().clear();
        manage.moveItem(admin.id(), hat, -1);
        manage.moveItem(admin.id(), cape, -1);
        manage.moveItem(admin.id(), ring, -1);
        assertThat(adminConnection.received()).filteredOn(ItemNotification.ItemSetChanged.class::isInstance)
                .containsExactly(
                        new ItemNotification.ItemSetChanged(1, List.of(SET_CAPE, SET_RING),
                                List.of(ItemEffect.fixed(118, 10))),
                        new ItemNotification.ItemSetChanged(1, List.of(SET_RING), List.of()),
                        ItemNotification.ItemSetChanged.removed(1));
        assertThat(console.execute(admin.id(), "ITEMSET 99").lines()).singleElement()
                .extracting(ConsoleLine::level).isEqualTo(ConsoleReply.Level.ERROR);
    }

    @Test
    void anotherHatTakesThePlaceAndTheFirstGoesBackToTheBag() {
        console.execute(admin.id(), "ITEM 8243");
        console.execute(admin.id(), "ITEM 8244");
        long first = items().getFirst().id().value();
        long second = items().getLast().id().value();
        manage.moveItem(admin.id(), first, EquipmentSlot.HAT.position());

        manage.moveItem(admin.id(), second, EquipmentSlot.HAT.position());

        assertThat(items()).extracting(Item::slot).containsExactly(Optional.empty(), Optional.of(EquipmentSlot.HAT));
        manage.moveItem(admin.id(), second, -1);
        assertThat(items()).extracting(Item::slot).containsOnly(Optional.empty());
        assertThat(presence.find(admin.id()).orElseThrow().accessories().hat()).isEmpty();
    }

    @Test
    void wrongSlotsAndHighLevelsAreRefused() {
        console.execute(admin.id(), "ITEM 8245");
        console.execute(admin.id(), "ITEM 468");
        long highLevel = items().getFirst().id().value();
        long bread = items().getLast().id().value();

        assertThat(manage.moveItem(admin.id(), highLevel, EquipmentSlot.HAT.position()))
                .isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.LEVEL_TOO_LOW));
        assertThat(manage.moveItem(admin.id(), bread, EquipmentSlot.HAT.position()))
                .isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.WRONG_SLOT));
        assertThat(manage.moveItem(admin.id(), 999, EquipmentSlot.HAT.position()))
                .isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.UNKNOWN_ITEM));
        assertThat(manage.moveItem(admin.id(), bread, 40))
                .isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.WRONG_SLOT));
    }

    @Test
    void aFavoriteIsNeitherDestroyedNorHandedOverUntilTheMarkIsRemoved() {
        console.execute(admin.id(), "ITEM 8243 MAX");
        console.execute(admin.id(), "ITEM 468 5");
        Item hat = items().getFirst();
        long bread = items().getLast().id().value();

        assertThat(manage.markFavorite(admin.id(), hat.id().value(), true)).isEqualTo(new InventoryResult.Done());

        assertThat(items().getFirst().isFavorite()).isTrue();
        assertThat(manage.destroyItem(admin.id(), hat.id().value(), 1))
                .isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.FAVORITE_ITEM));
        assertThat(inventories.findToHandOver(admin.id(), inventories.of(admin.id()), hat.id().value())).isEmpty();
        assertThat(adminConnection.received()).endsWith(new ItemNotification.FavoriteItemKept());
        assertThat(manage.moveItem(admin.id(), hat.id().value(), EquipmentSlot.HAT.position()))
                .as("a favorite can be worn").isEqualTo(new InventoryResult.Done());
        assertThat(items().getFirst().isFavorite()).isTrue();
        assertThat(manage.markFavorite(admin.id(), bread, true)).as("only equipment")
                .isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.UNKNOWN_ITEM));

        manage.moveItem(admin.id(), hat.id().value(), -1);
        manage.markFavorite(admin.id(), hat.id().value(), false);
        assertThat(items().getFirst()).isEqualTo(hat);
        assertThat(manage.destroyItem(admin.id(), hat.id().value(), 1)).isEqualTo(new InventoryResult.Done());
    }

    @Test
    void aCurseCanNeitherBeDestroyedNorHandedOver() {
        ItemTemplate weariness = new ItemTemplate(11552, "Fatigue", 30, ItemSuperType.CURSE, 1, 0, 0, List.of());
        List<ItemEffect> effects = List.of(ItemEffect.fixed(157, 200));
        inventories.give(admin.id(), weariness, 1, effects);
        long curse = items().getFirst().id().value();

        assertThat(manage.destroyItem(admin.id(), curse, 1))
                .isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.UNKNOWN_ITEM));
        assertThat(inventories.findToHandOver(admin.id(), inventories.of(admin.id()), curse)).isEmpty();
        assertThat(items()).hasSize(1);
    }

    @Test
    void destroyingRemovesSomeOrAllCopies() {
        console.execute(admin.id(), "ITEM 468 5");
        ItemId bread = items().getFirst().id();

        manage.destroyItem(admin.id(), bread.value(), 2);
        assertThat(items().getFirst().quantity()).isEqualTo(3);
        manage.destroyItem(admin.id(), bread.value(), 3);
        assertThat(items()).isEmpty();
        assertThat(adminConnection.received()).contains(new ItemNotification.ItemRemoved(bread));
    }

    @Test
    void kamasCommandAddsKamasAndRefreshesTheSheet() {
        assertThat(console.execute(admin.id(), "KAMAS 1500").lines()).singleElement()
                .extracting(ConsoleLine::level).isEqualTo(ConsoleReply.Level.SUCCESS);

        assertThat(characters.findById(admin.id()).orElseThrow().kamas()).isEqualTo(new Kamas(1500));
        assertThat(presence.find(admin.id()).orElseThrow().character().kamas()).isEqualTo(new Kamas(1500));
        assertThat(adminConnection.received()).contains(new ItemNotification.KamasReceived(1500))
                .hasAtLeastOneElementOfType(CharacterNotification.CharacteristicsChanged.class);
        assertThat(console.execute(admin.id(), "KAMAS -3").lines()).singleElement()
                .extracting(ConsoleLine::level).isEqualTo(ConsoleReply.Level.ERROR);
    }

    @Test
    void destroyingOrMarkingNeedsAPlayerInGameAndAKnownItem() {
        console.execute(admin.id(), "ITEM 468 5");
        long bread = items().getFirst().id().value();
        CharacterId nobody = new CharacterId(999);
        InventoryResult notInGame = new InventoryResult.Refused(InventoryResult.Reason.NOT_IN_GAME);
        InventoryResult unknown = new InventoryResult.Refused(InventoryResult.Reason.UNKNOWN_ITEM);

        assertThat(manage.destroyItem(nobody, bread, 1)).isEqualTo(notInGame);
        assertThat(manage.markFavorite(nobody, bread, true)).isEqualTo(notInGame);
        assertThat(manage.destroyItem(admin.id(), 0, 1)).isEqualTo(unknown);
        assertThat(manage.destroyItem(admin.id(), -bread, 1)).isEqualTo(unknown);
        assertThat(manage.markFavorite(admin.id(), 0, true)).isEqualTo(unknown);
        assertThat(manage.destroyItem(admin.id(), bread + 1000, 1)).isEqualTo(unknown);
        assertThat(items().getFirst().quantity()).isEqualTo(5);

        assertThat(manage.destroyItem(admin.id(), bread, 2)).isEqualTo(new InventoryResult.Done());
        assertThat(items().getFirst().quantity()).isEqualTo(3);
    }
}
