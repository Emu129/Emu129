package fr.emu129.application.service.character;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedBreeds;
import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryCharacterJobRepository;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryCombatData;
import fr.emu129.application.fake.InMemoryHouses;
import fr.emu129.application.fake.InMemoryInventoryRepository;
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
import fr.emu129.application.port.in.character.SpellBoostResult;
import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.ItemNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.service.admin.AdminConsoleService;
import fr.emu129.application.service.admin.CombatCommands;
import fr.emu129.application.service.admin.ConsoleCommandRegistry;
import fr.emu129.application.service.admin.FightCommands;
import fr.emu129.application.service.admin.GiftCommands;
import fr.emu129.application.service.admin.LevelCommands;
import fr.emu129.application.service.admin.MapCommands;
import fr.emu129.application.service.admin.TravelCommands;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.game.TeleportService;
import fr.emu129.application.service.house.Homes;
import fr.emu129.application.service.inventory.Consumables;
import fr.emu129.application.service.inventory.ManageInventoryService;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.job.Jobs;
import fr.emu129.application.service.vitality.Energies;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.BaseCharacteristics;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Characteristic;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.character.SpellSlot;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.scene.MapPopulator;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPosition;

class ProgressionServicesTest {

    private static final int MAP = 7411;
    private static final int HAT = 8243;
    private static final int RING = 8244;

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final TestClock clock = new TestClock();
    private final Lives lives = new Lives(characters, presence, clock);
    private final RecordingEventPublisher events = new RecordingEventPublisher();
    private final InMemoryInventoryRepository inventoryRepository = new InMemoryInventoryRepository();
    private final FixedExperience experience = new FixedExperience();
    private final Inventories inventories = new Inventories(inventoryRepository, characters, presence, experience, lives);
    private final InMemorySpellbookRepository spellbookRepository = new InMemorySpellbookRepository();
    private final Spellbooks spellbooks = new Spellbooks(spellbookRepository, new FixedBreeds());
    private final Progressions progressions = new Progressions(characters, presence, experience, spellbooks,
            inventories);
    private final ProgressCharacterService progress = new ProgressCharacterService(presence, spellbooks,
            progressions);
    private final InMemoryItemTemplates templates = new InMemoryItemTemplates().save(
            new ItemTemplate(HAT, "Coiffe du Bouftou", 16, ItemSuperType.HAT, 1, 5, 1000,
                    List.of(ItemEffect.fixed(125, 20))),
            new ItemTemplate(RING, "Anneau", 9, ItemSuperType.RING, 1, 2, 500, List.of()));
    private final EnterGameService enterGame = new EnterGameService(maps, inventories, presence, events, characters,
            new MapPosition(MAP, 311));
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
    private final ManageInventoryService manage = new ManageInventoryService(presence, inventories, templates,
            new Consumables(presence, lives, new Energies(characters, presence), progressions, spellbooks,
                    new Jobs(new InMemoryJobCatalog(), new InMemoryCharacterJobRepository(), presence, inventories, 1),
                    inventories,
                    new Gifts(templates, inventories, new SplittableRandom(1)),
                    new SavePoints(characters, new MapPosition(MAP, 311)),
                    new Homes(new InMemoryHouses(), new InMemoryOwnedHouses()),
                    new TeleportService(presence, maps, characters, events), maps, new SplittableRandom(1)));
    private final RecordingConnection adminConnection = new RecordingConnection();
    private final RecordingConnection playerConnection = new RecordingConnection();
    private final PlayerCharacter admin;
    private final PlayerCharacter player;

    ProgressionServicesTest() {
        maps.saveAll(List.of(new GameMap(MAP, "v", "", 15, 17, new MapCoordinates(4, -19, 440),
                "HhGaeaaaaa".repeat(479))));
        admin = character("Gardien");
        player = character("Joueur");
        enterGame.enterGame(admin, adminConnection, true);
        enterGame.enterGame(player, playerConnection, false);
        spellbooks.of(admin);
        spellbooks.of(player);
        adminConnection.received().clear();
        playerConnection.received().clear();
    }

    private PlayerCharacter character(String name) {
        return characters.add(new CharacterDraft(new AccountId(1), new CharacterName(name), Breed.IOP, Gender.MALE,
                new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO, new MapPosition(MAP, 100)));
    }

    private PlayerCharacter current(CharacterId id) {
        return presence.find(id).map(online -> online.character()).orElseGet(() -> characters.findById(id)
                .orElseThrow());
    }

    private ConsoleReply.Level run(String command) {
        ConsoleReply reply = console.execute(admin.id(), command);
        assertThat(reply.lines()).hasSize(1);
        return reply.lines().getFirst().level();
    }

    @Test
    void aNewCharacterKnowsTheSpellsOfItsLevel() {
        assertThat(spellbookRepository.load(player.id()).slots()).containsExactly(
                new SpellSlot(FixedBreeds.PRESSION, 1, 1), new SpellSlot(FixedBreeds.BOND, 1, 2));
    }

    @Test
    void levelCommandRaisesTheGameMasterAndTeachesSpells() {
        assertThat(run("LEVEL 6")).isEqualTo(ConsoleReply.Level.SUCCESS);

        PlayerCharacter raised = current(admin.id());
        assertThat(raised.level().value()).isEqualTo(6);
        assertThat(raised.progress()).isEqualTo(new Progress(FixedExperience.floorOf(6), 25, 5));
        assertThat(characters.findById(admin.id()).orElseThrow().level().value()).isEqualTo(6);
        assertThat(spellbookRepository.load(admin.id()).find(FixedBreeds.EPEE_DIVINE))
                .contains(new SpellSlot(FixedBreeds.EPEE_DIVINE, 1, 4));
        assertThat(adminConnection.received()).contains(new CharacterNotification.LevelChanged(6),
                new CharacterNotification.SpellLearned(FixedBreeds.CONCENTRATION),
                new CharacterNotification.SpellLearned(FixedBreeds.EPEE_DIVINE));
        assertThat(adminConnection.received()).hasAtLeastOneElementOfType(CharacterNotification.SpellsChanged.class)
                .hasAtLeastOneElementOfType(CharacterNotification.CharacteristicsChanged.class);
    }

    @Test
    void pointsAreSpentOnCharacteristicsAndSpells() {
        run("LEVEL 4 joueur");
        playerConnection.received().clear();

        assertThat(progress.boostCharacteristic(player.id(), Characteristic.VITALITY)).isTrue();
        assertThat(progress.boostCharacteristic(player.id(), Characteristic.STRENGTH)).isTrue();
        assertThat(current(player.id()).baseCharacteristics().get(Characteristic.VITALITY)).isEqualTo(2);
        assertThat(current(player.id()).progress().characteristicPoints()).isEqualTo(13);
        assertThat(playerConnection.received()).filteredOn(CharacterNotification.CharacteristicsChanged.class::isInstance)
                .last().satisfies(changed -> assertThat(((CharacterNotification.CharacteristicsChanged) changed).sheet()
                        .characteristics().maxLife()).isEqualTo(67));

        assertThat(progress.boostSpell(player.id(), FixedBreeds.PRESSION))
                .isEqualTo(new SpellBoostResult.Boosted(FixedBreeds.PRESSION, 2));
        assertThat(progress.boostSpell(player.id(), FixedBreeds.PRESSION))
                .isEqualTo(new SpellBoostResult.Boosted(FixedBreeds.PRESSION, 3));
        assertThat(current(player.id()).progress().spellPoints()).isZero();
        assertThat(progress.boostSpell(player.id(), FixedBreeds.PRESSION)).isInstanceOf(SpellBoostResult.Refused.class);
        assertThat(progress.boostSpell(player.id(), FixedBreeds.EPEE_DIVINE)).isInstanceOf(SpellBoostResult.Refused.class);
        assertThat(characters.findById(player.id()).orElseThrow().progress().spellPoints()).isZero();

        progress.moveSpell(player.id(), FixedBreeds.PRESSION, 7);
        assertThat(spellbookRepository.load(player.id()).find(FixedBreeds.PRESSION))
                .contains(new SpellSlot(FixedBreeds.PRESSION, 3, 7));

        assertThat(progress.removeSpellFromBar(player.id(), 7)).isTrue();
        assertThat(spellbookRepository.load(player.id()).find(FixedBreeds.PRESSION))
                .contains(new SpellSlot(FixedBreeds.PRESSION, 3, SpellSlot.NOT_IN_BAR));
        assertThat(progress.removeSpellFromBar(player.id(), 7)).as("already empty").isFalse();
    }

    @Test
    void aCharacteristicIsRaisedManyTimesAtOnceWithASingleSheet() {
        run("LEVEL 10 joueur");
        playerConnection.received().clear();

        assertThat(progress.boostCharacteristic(player.id(), Characteristic.STRENGTH, 12)).isTrue();

        assertThat(current(player.id()).baseCharacteristics().get(Characteristic.STRENGTH)).isEqualTo(12);
        assertThat(current(player.id()).progress().characteristicPoints()).isEqualTo(31);
        assertThat(characters.findById(player.id()).orElseThrow().progress().characteristicPoints()).isEqualTo(31);
        assertThat(playerConnection.received()).filteredOn(CharacterNotification.CharacteristicsChanged.class::isInstance)
                .hasSize(1);
    }

    @Test
    void aLockedCharacterGainsNoExperienceUntilItIsUnlocked() {
        long before = current(player.id()).progress().experience();
        assertThat(progress.isExperienceLocked(player.id())).isFalse();

        progress.lockExperience(player.id(), true);
        progressions.gainExperience(player.id(), 50);
        assertThat(progress.isExperienceLocked(player.id())).isTrue();
        assertThat(current(player.id()).progress().experience()).isEqualTo(before);

        progress.lockExperience(player.id(), false);
        progressions.gainExperience(player.id(), 50);
        assertThat(current(player.id()).progress().experience()).isEqualTo(before + 50);
    }

    @Test
    void withoutEnoughPointsNothingChangesButTheSheetIsSentAgain() {
        assertThat(progress.boostCharacteristic(player.id(), Characteristic.STRENGTH)).isFalse();
        assertThat(current(player.id()).baseCharacteristics()).isEqualTo(BaseCharacteristics.NONE);
        assertThat(playerConnection.received()).hasAtLeastOneElementOfType(CharacterNotification.CharacteristicsChanged.class);
    }

    @Test
    void loweringATargetUnequipsItAndResetsCharacteristicsAndSpells() {
        run("LEVEL 10 Joueur");
        progress.boostCharacteristic(player.id(), Characteristic.STRENGTH);
        progress.boostSpell(player.id(), FixedBreeds.PRESSION);
        inventories.give(player.id(), templates.findById(HAT).orElseThrow(), 1, List.of(ItemEffect.fixed(125, 20)));
        inventories.give(player.id(), templates.findById(RING).orElseThrow(), 1, List.of());
        inventoryRepository.load(player.id()).items().forEach(item -> manage.moveItem(player.id(), item.id().value(),
                item.template().superType() == ItemSuperType.HAT ? EquipmentSlot.HAT.position()
                        : EquipmentSlot.LEFT_RING.position()));
        assertThat(inventoryRepository.load(player.id()).items()).allMatch(Item::isEquipped);
        playerConnection.received().clear();

        ConsoleReply reply = console.execute(admin.id(), "level 4 joueur");

        assertThat(reply.lines()).singleElement().satisfies(line -> {
            assertThat(line.level()).isEqualTo(ConsoleReply.Level.SUCCESS);
            assertThat(line.text()).contains("Joueur", "10", "4", "2 objets retirés");
        });
        PlayerCharacter lowered = current(player.id());
        assertThat(lowered.level().value()).isEqualTo(4);
        assertThat(lowered.progress()).isEqualTo(new Progress(FixedExperience.floorOf(4), 15, 3));
        assertThat(lowered.baseCharacteristics()).isEqualTo(BaseCharacteristics.NONE);
        assertThat(inventoryRepository.load(player.id()).items()).noneMatch(Item::isEquipped);
        assertThat(spellbookRepository.load(player.id()).slots()).containsExactly(
                new SpellSlot(FixedBreeds.PRESSION, 1, 1), new SpellSlot(FixedBreeds.BOND, 1, 2),
                new SpellSlot(FixedBreeds.CONCENTRATION, 1, 3));
        assertThat(playerConnection.received()).contains(new CharacterNotification.LevelChanged(4))
                .hasAtLeastOneElementOfType(ItemNotification.ItemMoved.class)
                .hasAtLeastOneElementOfType(MapNotification.AccessoriesChanged.class);
        assertThat(adminConnection.received()).hasAtLeastOneElementOfType(MapNotification.AccessoriesChanged.class);
    }

    @Test
    void offlineCharactersCanChangeLevelToo() {
        PlayerCharacter away = character("Absent");

        assertThat(run("LEVEL 20 absent")).isEqualTo(ConsoleReply.Level.SUCCESS);

        assertThat(characters.findById(away.id()).orElseThrow().level().value()).isEqualTo(20);
        assertThat(spellbookRepository.load(away.id()).slots()).hasSize(4);
    }

    @Test
    void mistakesAreExplained() {
        assertThat(run("LEVEL")).isEqualTo(ConsoleReply.Level.ERROR);
        assertThat(run("LEVEL 0")).isEqualTo(ConsoleReply.Level.ERROR);
        assertThat(run("LEVEL 201")).isEqualTo(ConsoleReply.Level.ERROR);
        assertThat(run("LEVEL dix")).isEqualTo(ConsoleReply.Level.ERROR);
        assertThat(run("LEVEL 5 Personne")).isEqualTo(ConsoleReply.Level.ERROR);
        assertThat(run("LEVEL 1")).isEqualTo(ConsoleReply.Level.INFO);
        assertThat(console.execute(player.id(), "LEVEL 50").lines()).singleElement()
                .extracting(ConsoleLine::level).isEqualTo(ConsoleReply.Level.ERROR);
        assertThat(current(player.id()).level().value()).isEqualTo(1);
    }
}
