package fr.emu129.application.service.world;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryBankRepository;
import fr.emu129.application.fake.InMemoryCharacterJobRepository;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryEmoteRepository;
import fr.emu129.application.fake.InMemoryInteractiveObjects;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryItemTemplates;
import fr.emu129.application.fake.InMemoryJobCatalog;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryMonsterRepository;
import fr.emu129.application.fake.InMemoryNpcRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemoryTeleporters;
import fr.emu129.application.fake.ManualFightScheduler;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.SceneryMaps;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.world.UseInteractiveObjectUseCase.ChestOpened;
import fr.emu129.application.port.in.world.UseInteractiveObjectUseCase.FightRequested;
import fr.emu129.application.port.in.world.UseInteractiveObjectUseCase.Healed;
import fr.emu129.application.port.in.world.UseInteractiveObjectUseCase.ObjectFrame;
import fr.emu129.application.port.in.world.UseInteractiveObjectUseCase.Passage;
import fr.emu129.application.port.in.world.UseInteractiveObjectUseCase.Reason;
import fr.emu129.application.port.in.world.UseInteractiveObjectUseCase.Refused;
import fr.emu129.application.port.in.world.UseInteractiveObjectUseCase.Started;
import fr.emu129.application.port.in.world.UseInteractiveObjectUseCase.Teleported;
import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.ItemNotification;
import fr.emu129.application.port.out.JobNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.service.character.SavePoints;
import fr.emu129.application.service.exchange.ExchangeService;
import fr.emu129.application.service.exchange.TrashBins;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.game.TeleportService;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.job.Jobs;
import fr.emu129.application.service.job.ResourceProtectors;
import fr.emu129.application.service.social.KnownEmotes;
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
import fr.emu129.domain.item.InventoryChange;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.monster.SummonedMonster;
import fr.emu129.domain.scene.MapPopulator;
import fr.emu129.domain.scene.SceneryTouch;
import fr.emu129.domain.scene.Teleporter;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.Gate;
import fr.emu129.domain.world.InteractiveObjectFrame;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Skill;

/** Puits, sources, statues de classe et ressources des métiers. */
class InteractiveObjectsTest {

    private static final int MAP = 7411;
    private static final int INCARNAM = 10354;
    private static final int CELLS = 479;
    /** Cellule praticable sans objet. */
    private static final String PLAIN_CELL = "HhGaeaaaaa";

    private static final int WELL_CELL = 120;
    private static final int ASH_CELL = 121;
    private static final int STATUE_CELL = 124;
    private static final int SPRING_CELL = 125;
    private static final int CAULDRON_CELL = 126;
    private static final int LEVER_CELL = 127;
    private static final int CHESTNUT_CELL = 128;
    private static final int HEAP_CELL = 129;
    private static final int BIN_CELL = 130;
    private static final int KOINKOIN_CELL = 131;
    private static final int STRENGTH_CELL = 132;
    private static final int CANDLE_CELL = 133;
    private static final int SKULL_CELL = 99;

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final RecordingEventPublisher events = new RecordingEventPublisher();
    private final Lives lives = new Lives(characters, presence, new TestClock());
    private final Inventories inventories = new Inventories(new InMemoryInventoryRepository(), characters, presence,
            new FixedExperience(), lives);
    private final KnownEmotes emotes = new KnownEmotes(presence, new InMemoryEmoteRepository(), inventories, List.of());
    private final InMemoryItemTemplates templates = new InMemoryItemTemplates().save(
            new ItemTemplate(311, "Eau", 48, ItemSuperType.RESOURCE, 1, 1, 2, List.of()))
            .save(new ItemTemplate(537, "Patate", 48, ItemSuperType.RESOURCE, 1, 1, 2, List.of()))
            .save(new ItemTemplate(InMemoryJobCatalog.ASH_WOOD, "Bois de Frêne", 38, ItemSuperType.RESOURCE, 1, 5,
                    10, List.of()))
            .save(new ItemTemplate(InMemoryJobCatalog.LUMBERJACK_AXE, "Hache de l'apprenti bûcheron", 19,
                    ItemSuperType.WEAPON, 1, 10, 50, List.of()))
            .save(new ItemTemplate(13162, "Brise d'Aerdala", 24, ItemSuperType.QUEST, 1, 1, 0, List.of()))
            .save(new ItemTemplate(6661, "Canne à Koinkoin", 20, ItemSuperType.WEAPON, 1, 10, 50, List.of()))
            .save(new ItemTemplate(6659, "Faux Koinkoin", 48, ItemSuperType.RESOURCE, 1, 10, 50, List.of()))
            .save(new ItemTemplate(13818, "Don Ébène", 136, ItemSuperType.SOURCE_GIFT, 1, 0, 0,
                    List.of(ItemEffect.fixed(112, 5), ItemEffect.fixed(2196, 120), ItemEffect.fixed(2197, 250))));
    private final InMemoryInteractiveObjects objects = new InMemoryInteractiveObjects()
            .graphic(7519, 84).skill(new Skill(102, 84, Skill.BASIC_JOB_ID))
            .graphic(7510, 48).skill(new Skill(42, 48, Skill.BASIC_JOB_ID))
            .graphic(7500, 1).skill(new Skill(6, 1, 2))
            .graphic(7501, 33).skill(new Skill(39, 33, 2))
            .graphic(1853, 128).skill(new Skill(183, 128, Skill.BASIC_JOB_ID))
            .graphic(7004, 56).skill(new Skill(62, 56, Skill.BASIC_JOB_ID))
            .graphic(7017, 60).skill(new Skill(111, 60, Skill.BASIC_JOB_ID))
            .graphic(7020, 127).skill(new Skill(179, 127, Skill.BASIC_JOB_ID))
            .graphic(7352, 105).skill(new Skill(153, 105, Skill.BASIC_JOB_ID))
            .graphic(7549, 104).skill(new Skill(152, 104, Skill.BASIC_JOB_ID))
            .graphic(7546, 102).skill(new Skill(150, 102, Skill.BASIC_JOB_ID))
            .graphic(1016, 132).skill(new Skill(190, 132, Skill.BASIC_JOB_ID));
    private final ManualFightScheduler scheduler = new ManualFightScheduler();
    private final TestClock clock = new TestClock();
    private final List<Integer> objectives = new ArrayList<>();
    private final Shrines shrines = shrines();
    private final EnterGameService enterGame = new EnterGameService(maps, inventories, presence, events, characters,
            new MapPosition(MAP, 311));
    private final UseInteractiveObjectService service = new UseInteractiveObjectService(presence, maps, objects,
            new TeleportService(presence, maps, characters, events),
            new Gifts(templates, inventories, new SplittableRandom(1)), lives, scheduler, new SplittableRandom(1),
            breed -> new MapPosition(INCARNAM, 200 + breed.id()));
    private final InMemoryCharacterJobRepository jobRepository = new InMemoryCharacterJobRepository();
    private final Jobs jobs = new Jobs(new InMemoryJobCatalog(), jobRepository, presence, inventories, 1);
    private final UseInteractiveObjectService harvesting = new UseInteractiveObjectService(presence, maps, objects,
            new TeleportService(presence, maps, characters, events),
            new Gifts(templates, inventories, new SplittableRandom(1)), lives, scheduler, new SplittableRandom(1),
            breed -> new MapPosition(INCARNAM, 200), Optional.of(jobs), Optional.empty(), Optional.empty());
    private final RecordingConnection connection = new RecordingConnection();
    private final RecordingConnection neighbour = new RecordingConnection();
    private final PlayerCharacter player;
    private final PlayerCharacter other;

    InteractiveObjectsTest() {
        StringBuilder cells = new StringBuilder(PLAIN_CELL.repeat(CELLS));
        SceneryMaps.placeObject(cells, WELL_CELL, 7519);
        SceneryMaps.placeObject(cells, ASH_CELL, 7500);
        SceneryMaps.placeObject(cells, HEAP_CELL, 7510);
        SceneryMaps.placeObject(cells, STATUE_CELL, 1853);
        SceneryMaps.placeObject(cells, SPRING_CELL, 7004);
        SceneryMaps.placeObject(cells, CAULDRON_CELL, 7017);
        SceneryMaps.placeObject(cells, LEVER_CELL, 7020);
        SceneryMaps.placeObject(cells, CHESTNUT_CELL, 7501);
        SceneryMaps.placeObject(cells, BIN_CELL, 7352);
        SceneryMaps.placeObject(cells, KOINKOIN_CELL, 7549);
        SceneryMaps.placeObject(cells, STRENGTH_CELL, 7546);
        SceneryMaps.placeObject(cells, CANDLE_CELL, 1016);
        maps.saveAll(List.of(
                new GameMap(MAP, "v", "", 15, 17, new MapCoordinates(4, -19, 440), cells.toString()),
                new GameMap(INCARNAM, "v", "", 15, 17, new MapCoordinates(0, 0, 440), PLAIN_CELL.repeat(CELLS))));
        player = add("Puiseur", 1);
        other = add("Voisin", 1);
        enterGame.enterGame(player, connection, false);
        enterGame.enterGame(other, neighbour, false);
        connection.received().clear();
        neighbour.received().clear();
    }

    private PlayerCharacter add(String name, int level) {
        return characters.add(new CharacterDraft(new AccountId(level * 10 + name.length()), new CharacterName(name),
                Breed.IOP, Gender.MALE, new Level(level), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(MAP, 100)));
    }

    private int water() {
        return inventories.of(player.id()).items().stream().filter(item -> item.template().id() == 311)
                .mapToInt(Item::quantity).sum();
    }

    @Test
    void anObjectWatchedByAModuleAnswersToItAlone() {
        List<CharacterId> touched = new ArrayList<>();
        MapPosition lever = new MapPosition(MAP, LEVER_CELL);
        service.watchTouchesWith(object -> object.equals(lever) ? Optional.of(touched::add) : Optional.empty());

        assertThat(service.use(player.id(), LEVER_CELL, 179)).isEqualTo(new Started(0));
        assertThat(touched).containsExactly(player.id());
        assertThat(service.use(player.id(), WELL_CELL, 102)).isEqualTo(new Started(1500));
        assertThat(touched).as("only the watched object").hasSize(1);
    }

    @Test
    void potatoesArePickedFromTheHeapOfAMilitia() {
        assertThat(service.use(player.id(), HEAP_CELL, 42)).isEqualTo(new Started(1500));
        scheduler.runNext();

        assertThat(inventories.of(player.id()).carried(537)).isBetween(1, 10);
        assertThat(scheduler.delays()).containsExactly(Duration.ofSeconds(5));
    }

    @Test
    void drawingWaterEmptiesTheWellUntilItRefills() {
        assertThat(service.use(player.id(), WELL_CELL, 102)).isEqualTo(new Started(1500));
        assertThat(neighbour.received()).containsExactly(
                new MapNotification.InteractiveObjectUsed(player.id(), WELL_CELL, 1500, 4),
                new MapNotification.InteractiveObjectChanged(WELL_CELL, InteractiveObjectFrame.EMPTYING, false));
        assertThat(service.use(other.id(), WELL_CELL, 102)).as("someone is already drawing")
                .isEqualTo(new Refused(Reason.OBJECT_BUSY));
        assertThat(scheduler.delays()).containsExactly(Duration.ofMillis(1500));

        scheduler.runNext();
        assertThat(water()).isBetween(1, 10);
        assertThat(connection.received()).contains(
                new MapNotification.InteractiveObjectChanged(WELL_CELL, InteractiveObjectFrame.EMPTY, false),
                new ItemNotification.ItemsReceived(311, water()));
        assertThat(service.use(other.id(), WELL_CELL, 102)).as("the well is empty")
                .isEqualTo(new Refused(Reason.OBJECT_BUSY));
        assertThat(service.objectsAround(other.id()))
                .containsExactly(new ObjectFrame(WELL_CELL, InteractiveObjectFrame.EMPTY));
        assertThat(scheduler.delays()).containsExactly(Duration.ofMinutes(2));

        neighbour.received().clear();
        scheduler.runNext();
        assertThat(neighbour.received()).containsExactly(
                new MapNotification.InteractiveObjectChanged(WELL_CELL, InteractiveObjectFrame.REFILLING, true));
        assertThat(service.objectsAround(other.id())).isEmpty();
        assertThat(service.use(other.id(), WELL_CELL, 102)).isInstanceOf(Started.class);
    }

    private int ashWood() {
        return inventories.of(player.id()).items().stream()
                .filter(item -> item.template().id() == InMemoryJobCatalog.ASH_WOOD)
                .mapToInt(Item::quantity).sum();
    }

    /** Met une hache de bûcheron dans la main du personnage. */
    private void wieldAxe(PlayerCharacter wielder) {
        wield(wielder, InMemoryJobCatalog.LUMBERJACK_AXE);
    }

    private void wield(PlayerCharacter wielder, int templateId) {
        Item axe = inventories.apply(wielder.id(), inventories.of(wielder.id()),
                        inventories.of(wielder.id()).add(templates.findById(templateId)
                                .orElseThrow(), 1, List.of()))
                .items().stream().filter(item -> item.template().id() == templateId).findFirst().orElseThrow();
        inventories.apply(wielder.id(), inventories.of(wielder.id()),
                List.of(new InventoryChange.Moved(axe.id(), Optional.of(EquipmentSlot.WEAPON))));
    }

    @Test
    void harvestingNeedsTheJobAtTheRequiredLevelAndItsTool() {
        assertThat(harvesting.use(player.id(), ASH_CELL, InMemoryJobCatalog.CUT_ASH))
                .isEqualTo(new Refused(Reason.JOB_REQUIRED));
        jobs.learn(player.id(), InMemoryJobCatalog.LUMBERJACK);
        assertThat(harvesting.use(player.id(), ASH_CELL, InMemoryJobCatalog.CUT_ASH))
                .isEqualTo(new Refused(Reason.TOOL_REQUIRED));

        connection.received().clear();
        wieldAxe(player);
        assertThat(connection.received()).as("the client now offers the lumberjack's skills")
                .contains(new JobNotification.CurrentJobChanged(OptionalInt.of(InMemoryJobCatalog.LUMBERJACK)));
        assertThat(harvesting.use(player.id(), CHESTNUT_CELL, InMemoryJobCatalog.CUT_CHESTNUT))
                .as("chestnut trees are cut from level 10").isEqualTo(new Refused(Reason.JOB_REQUIRED));
        assertThat(harvesting.use(player.id(), ASH_CELL, InMemoryJobCatalog.CUT_ASH)).isInstanceOf(Started.class);
    }

    @Test
    void harvestingGivesResourcesAndJobExperienceThenTheResourceGrowsBack() {
        jobs.learn(player.id(), InMemoryJobCatalog.LUMBERJACK);
        wieldAxe(player);
        neighbour.received().clear();
        connection.received().clear();

        assertThat(harvesting.use(player.id(), ASH_CELL, InMemoryJobCatalog.CUT_ASH)).isEqualTo(new Started(11_900));
        assertThat(neighbour.received()).containsExactly(
                new MapNotification.InteractiveObjectUsed(player.id(), ASH_CELL, 11_900, OptionalInt.empty()),
                new MapNotification.InteractiveObjectChanged(ASH_CELL, InteractiveObjectFrame.EMPTYING, false));
        assertThat(harvesting.use(other.id(), ASH_CELL, InMemoryJobCatalog.CUT_ASH)).as("the neighbour is no lumberjack")
                .isEqualTo(new Refused(Reason.JOB_REQUIRED));
        assertThat(scheduler.delays()).containsExactly(Duration.ofMillis(11_900));

        scheduler.runNext();
        assertThat(ashWood()).isBetween(1, 2);
        assertThat(connection.received()).contains(
                new MapNotification.InteractiveObjectChanged(ASH_CELL, InteractiveObjectFrame.EMPTY, false),
                new ItemNotification.ItemsReceived(InMemoryJobCatalog.ASH_WOOD, ashWood()),
                new JobNotification.HarvestedQuantityShown(player.id(), ashWood()));
        assertThat(jobs.of(player.id()).find(InMemoryJobCatalog.LUMBERJACK).orElseThrow().experience())
                .isEqualTo(10);
        assertThat(harvesting.objectsAround(other.id()))
                .containsExactly(new ObjectFrame(ASH_CELL, InteractiveObjectFrame.EMPTY));
        assertThat(scheduler.delays()).containsExactly(Duration.ofMinutes(3));

        scheduler.runNext();
        assertThat(neighbour.received()).endsWith(
                new MapNotification.InteractiveObjectChanged(ASH_CELL, InteractiveObjectFrame.REFILLING, true));
        assertThat(harvesting.objectsAround(other.id())).isEmpty();
    }

    @Test
    void aHarvestWakesTheProtectorOfTheResource() {
        List<SummonedMonster> awoken = new ArrayList<>();
        jobs.learn(player.id(), InMemoryJobCatalog.LUMBERJACK);
        wieldAxe(player);
        harvestAsh(100, awoken);
        assertThat(awoken).as("the protectors spare the beginners").isEmpty();

        jobs.setLevel(player.id(), InMemoryJobCatalog.LUMBERJACK, 30);
        harvestAsh(0, awoken);
        assertThat(awoken).as("no chance at all").isEmpty();
        harvestAsh(100, awoken);
        assertThat(awoken).containsExactly(new SummonedMonster(InMemoryJobCatalog.ENCHANTED_ASH, 1));
    }

    /** Coupe un frêne jusqu'au bout ; les protecteurs qui se réveillent s'ajoutent à cette liste. */
    private void harvestAsh(double chance, List<SummonedMonster> awoken) {
        ResourceProtectors protectors = new ResourceProtectors(jobs.catalog(),
                (harvester, protector) -> awoken.add(protector), new SplittableRandom(1), chance);
        UseInteractiveObjectService forest = new UseInteractiveObjectService(presence, maps, objects,
                new TeleportService(presence, maps, characters, events),
                new Gifts(templates, inventories, new SplittableRandom(1)), lives, scheduler, new SplittableRandom(1),
                breed -> new MapPosition(INCARNAM, 200), Optional.of(jobs), Optional.empty(), Optional.of(protectors));
        assertThat(forest.use(player.id(), ASH_CELL, InMemoryJobCatalog.CUT_ASH)).isInstanceOf(Started.class);
        scheduler.runNext();
        scheduler.runNext();
    }

    @Test
    void anotherLumberjackCannotCutATreeBeingCut() {
        jobs.learn(player.id(), InMemoryJobCatalog.LUMBERJACK);
        wieldAxe(player);
        jobs.learn(other.id(), InMemoryJobCatalog.LUMBERJACK);
        wieldAxe(other);
        assertThat(harvesting.use(player.id(), ASH_CELL, InMemoryJobCatalog.CUT_ASH)).isInstanceOf(Started.class);
        assertThat(harvesting.use(other.id(), ASH_CELL, InMemoryJobCatalog.CUT_ASH))
                .isEqualTo(new Refused(Reason.OBJECT_BUSY));
    }

    @Test
    void jobSkillsAreRefusedWithoutJobs() {
        assertThat(service.use(player.id(), ASH_CELL, 6)).isEqualTo(new Refused(Reason.JOB_REQUIRED));
        assertThat(connection.received()).isEmpty();
    }

    @Test
    void aSkillMustMatchTheObjectOnTheCell() {
        assertThat(service.use(player.id(), ASH_CELL, 102)).isEqualTo(new Refused(Reason.NO_SUCH_OBJECT));
        assertThat(service.use(player.id(), 300, 102)).as("no object there")
                .isEqualTo(new Refused(Reason.NO_SUCH_OBJECT));
        assertThat(service.use(player.id(), WELL_CELL, 999)).isEqualTo(new Refused(Reason.NO_SUCH_OBJECT));
        assertThat(service.use(player.id(), LEVER_CELL, 179)).isEqualTo(new Refused(Reason.NOT_SUPPORTED));
    }

    @Test
    void classStatuesTakeEveryoneBackToIncarnam() {
        assertThat(service.use(player.id(), STATUE_CELL, 183)).isInstanceOf(Teleported.class);
        assertThat(presence.find(player.id()).orElseThrow().mapId()).isEqualTo(INCARNAM);
        assertThat(presence.find(player.id()).orElseThrow().cellId()).as("by the statue of its class")
                .isEqualTo(200 + player.breed().id());

        PlayerCharacter veteran = add("Ancien", 200);
        enterGame.enterGame(veteran, new RecordingConnection(), false);
        assertThat(service.use(veteran.id(), STATUE_CELL, 183)).as("at any level").isInstanceOf(Teleported.class);
        assertThat(presence.find(veteran.id()).orElseThrow().mapId()).isEqualTo(INCARNAM);
    }

    @Test
    void springsAndCauldronsGiveBackAllLife() {
        lives.setLifeLost(player.id(), 30);
        assertThat(service.use(player.id(), SPRING_CELL, 62)).isEqualTo(new Healed(30));
        assertThat(connection.received()).contains(new CharacterNotification.LifeRestored(30));
        assertThat(presence.find(player.id()).orElseThrow().character().lifeLost()).isZero();

        PlayerCharacter veteran = add("Ancien", 6);
        enterGame.enterGame(veteran, new RecordingConnection(), false);
        lives.setLifeLost(veteran.id(), 10);
        assertThat(service.use(veteran.id(), SPRING_CELL, 62)).as("youth springs are for beginners")
                .isEqualTo(new Refused(Reason.LEVEL_TOO_HIGH));
        assertThat(service.use(veteran.id(), CAULDRON_CELL, 111)).isEqualTo(new Healed(10));
    }

    @Test
    void aPlinthTeachesItsEmoteForGood() {
        UseInteractiveObjectService fitted = fitted(1, Map.of(new MapPosition(MAP, SKULL_CELL), new SceneryTouch.TeachEmote(5)));
        assertThat(emotes.of(player.id()).knows(5)).isFalse();
        assertThat(fitted.touch(player.id(), SKULL_CELL)).isEqualTo(new Started(0));
        assertThat(emotes.of(player.id()).knows(5)).isTrue();
        assertThat(emotes.of(other.id()).knows(5)).isFalse();
    }

    /** Branche leviers, poubelles et objets à toucher sur le service. */
    private UseInteractiveObjectService fitted(int seed, Map<MapPosition, SceneryTouch> touches) {
        TeleportService teleport = new TeleportService(presence, maps, characters, events);
        UseInteractiveObjectService fitted = new UseInteractiveObjectService(presence, maps, objects, teleport,
                new Gifts(templates, inventories, new SplittableRandom(1)), lives, scheduler,
                new SplittableRandom(seed), breed -> new MapPosition(INCARNAM, 200));
        ExchangeService exchanges = new ExchangeService(presence, maps,
                new MapPopulations(new InMemoryNpcRepository(), new InMemoryMonsterRepository(),
                        new InMemoryTeleporters(), new MapPopulator(new SplittableRandom(1))),
                templates, inventories, new InMemoryBankRepository(), new SplittableRandom(1));
        Gate gate = new Gate(1, Set.of(new MapPosition(MAP, 50)), Set.of(new MapPosition(MAP, 50)),
                Set.of(new MapPosition(MAP, LEVER_CELL)), List.of(), Duration.ofSeconds(30), Optional.empty());
        fitted.fitWith(new Gates(() -> List.of(gate), presence, maps, scheduler),
                new MovingMaze(List::of, presence, new SplittableRandom(1)),
                new TouchableScenery(position -> Optional.ofNullable(touches.get(position)), teleport,
                        new SavePoints(characters, new MapPosition(INCARNAM, 210)), inventories, emotes,
                        new Gifts(templates, inventories, new SplittableRandom(1)), shrines),
                new TrashBins(exchanges), inventories);
        return fitted;
    }

    @Test
    void aLeverIsPulledOnceUntilItComesBack() {
        UseInteractiveObjectService fitted = fitted(1, Map.of());
        assertThat(fitted.passagesAround(player.id())).containsExactly(new Passage(50, false));
        assertThat(fitted.use(player.id(), LEVER_CELL, 179)).isEqualTo(new Started(0));
        assertThat(fitted.use(other.id(), LEVER_CELL, 179)).isEqualTo(new Refused(Reason.OBJECT_BUSY));
        assertThat(fitted.passagesAround(player.id())).isEmpty();
        assertThat(fitted.objectsAround(other.id())).containsExactly(
                new ObjectFrame(50, InteractiveObjectFrame.OPEN),
                new ObjectFrame(LEVER_CELL, InteractiveObjectFrame.PULLED));
    }

    @Test
    void aSpectralCandleLeavesOneRelicAndLeadsBack() {
        MapPosition entrance = new MapPosition(INCARNAM, 118);
        UseInteractiveObjectService fitted = fitted(1, Map.of(new MapPosition(MAP, CANDLE_CELL),
                new SceneryTouch.RelicCandle(13162, entrance)));

        assertThat(fitted.use(player.id(), CANDLE_CELL, 190)).isInstanceOf(Teleported.class);
        assertThat(inventories.of(player.id()).carried(13162)).isOne();
        assertThat(presence.find(player.id()).orElseThrow().mapId()).isEqualTo(INCARNAM);

        inventories.give(other.id(), templates.findById(13162).orElseThrow(), 1, List.of());
        assertThat(fitted.use(other.id(), CANDLE_CELL, 190)).isInstanceOf(Teleported.class);
        assertThat(inventories.of(other.id()).carried(13162)).as("never two of them").isOne();
    }

    @Test
    void aBinIsSharedByEverybody() {
        UseInteractiveObjectService fitted = fitted(1, Map.of());
        assertThat(fitted.use(player.id(), BIN_CELL, 153))
                .isInstanceOfSatisfying(ChestOpened.class, bin -> assertThat(bin.content().items().items()).isEmpty());
        assertThat(fitted.use(player.id(), BIN_CELL, 153)).isEqualTo(new Refused(Reason.OBJECT_BUSY));
        assertThat(fitted.use(other.id(), BIN_CELL, 153)).isInstanceOf(ChestOpened.class);
    }

    @Test
    void aKoinkoinIsFishedWithARodThatServesOnce() {
        UseInteractiveObjectService fitted = fitted(1, Map.of());
        assertThat(fitted.use(player.id(), KOINKOIN_CELL, 152)).isEqualTo(new Refused(Reason.TOOL_REQUIRED));
        int caught = 0;
        for (int tries = 0; tries < 20; tries++) {
            wield(player, 6661);
            assertThat(fitted.use(player.id(), KOINKOIN_CELL, 152)).isEqualTo(new Started(2900));
            assertThat(inventories.of(player.id()).equippedIn(EquipmentSlot.WEAPON)).isEmpty();
            scheduler.runNext();
            scheduler.runNext();
            caught = inventories.of(player.id()).carried(6659);
        }
        assertThat(caught).isBetween(1, 19);
    }

    @Test
    void theBellOfTheStrengthMachineGoesUpAndDown() {
        assertThat(service.use(player.id(), STRENGTH_CELL, 150)).isEqualTo(new Started(5000));
        assertThat(service.use(other.id(), STRENGTH_CELL, 150)).isEqualTo(new Refused(Reason.OBJECT_BUSY));
        scheduler.runNext();
        assertThat(neighbour.received()).containsExactly(
                new MapNotification.InteractiveObjectChanged(STRENGTH_CELL, InteractiveObjectFrame.STRUCK, false),
                new MapNotification.InteractiveObjectChanged(STRENGTH_CELL, InteractiveObjectFrame.FULL, true));
    }

    @Test
    void someObjectsOnlyHaveToBeTouched() {
        MapPosition skull = new MapPosition(MAP, SKULL_CELL);
        MapPosition far = new MapPosition(MAP, 400);
        SummonedMonster guardian = new SummonedMonster(272, 1);
        assertThat(fitted(1, Map.of(skull, new SceneryTouch.Fight(guardian), far, new SceneryTouch.Fight(guardian)))
                .touch(player.id(), SKULL_CELL)).isEqualTo(new FightRequested(guardian));
        assertThat(fitted(1, Map.of(far, new SceneryTouch.Fight(guardian))).touch(player.id(), 400))
                .as("too far away").isEqualTo(new Refused(Reason.NO_SUCH_OBJECT));

        UseInteractiveObjectService locked = fitted(1, Map.of(skull, new SceneryTouch.Travel(
                new Teleporter(skull, new MapPosition(INCARNAM, 118),
                        List.of(new Teleporter.Toll(311, "Eau", 1, true))), OptionalInt.of(4))));
        assertThat(locked.touch(player.id(), SKULL_CELL)).isEqualTo(new Refused(Reason.TOLL_REQUIRED));
        inventories.give(player.id(), templates.findById(311).orElseThrow(), 1, List.of());
        assertThat(locked.touch(player.id(), SKULL_CELL)).isInstanceOfSatisfying(Teleported.class,
                teleported -> assertThat(teleported.cinematicId()).hasValue(4));
        assertThat(water()).as("the key is gone").isZero();
        assertThat(presence.find(player.id()).orElseThrow().cellId()).isEqualTo(118);

        assertThat(fitted(1, Map.of(skull, new SceneryTouch.ReturnToSavedPosition())).touch(other.id(), SKULL_CELL))
                .isInstanceOf(Teleported.class);
        assertThat(presence.find(other.id()).orElseThrow().cellId()).isEqualTo(210);
    }

    @Test
    void theSourceGrantsOneGiftForTwoHours() {
        UseInteractiveObjectService fitted = fitted(1, Map.of(new MapPosition(MAP, SKULL_CELL),
                new SceneryTouch.Shrine(OptionalInt.of(4695), List.of(13818))));

        assertThat(fitted.touch(player.id(), SKULL_CELL)).isEqualTo(new Started(0));
        assertThat(objectives).containsExactly(4695);
        assertThat(gift()).hasValueSatisfying(gift -> assertThat(gift.effects().getFirst())
                .isEqualTo(ItemEffect.fixed(112, 5)));
        assertThat(scheduler.delays()).containsExactly(Duration.ofMinutes(120).plusSeconds(1));

        Optional<Item> first = gift();
        clock.advance(Duration.ofMinutes(119));
        shrines.refresh(player.id());
        fitted.touch(player.id(), SKULL_CELL);
        assertThat(gift().map(Item::id)).as("un seul à la fois").isEqualTo(first.map(Item::id));
        assertThat(gift().orElseThrow().effects()).contains(ItemEffect.fixed(2196, 1));

        clock.advance(Duration.ofMinutes(1));
        scheduler.runNext();
        assertThat(gift()).isEmpty();
        fitted.touch(player.id(), SKULL_CELL);
        assertThat(gift()).isPresent();
    }

    @Test
    void theEmeraldGiftHealsAfterEachFight() {
        fitted(1, Map.of(new MapPosition(MAP, SKULL_CELL), new SceneryTouch.Shrine(OptionalInt.empty(),
                List.of(13818)))).touch(player.id(), SKULL_CELL);
        lives.setLifeLost(player.id(), 300);
        lives.setLifeLost(other.id(), 300);

        shrines.backFromFight(player.id());
        shrines.backFromFight(other.id());

        assertThat(characters.findById(player.id()).orElseThrow().lifeLost()).isEqualTo(50);
        assertThat(characters.findById(other.id()).orElseThrow().lifeLost()).isEqualTo(300);
    }

    @Test
    void aFrescoOnlyFulfilsItsObjective() {
        fitted(1, Map.of(new MapPosition(MAP, SKULL_CELL), new SceneryTouch.Shrine(OptionalInt.of(4690), List.of())))
                .touch(player.id(), SKULL_CELL);

        assertThat(objectives).containsExactly(4690);
        assertThat(gift()).isEmpty();
    }

    private Optional<Item> gift() {
        return inventories.of(player.id()).equippedIn(EquipmentSlot.SOURCE_GIFT);
    }

    private Shrines shrines() {
        Shrines created = new Shrines(presence, inventories, templates, scheduler, lives, clock, new SplittableRandom(1));
        created.completeObjectivesWith((characterId, objectiveId) -> objectives.add(objectiveId));
        return created;
    }
}
