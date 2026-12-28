package fr.emu129.application.service.character;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedBreeds;
import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryCharacterJobRepository;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryCombatData;
import fr.emu129.application.fake.InMemoryEmoteRepository;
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
import fr.emu129.application.port.in.character.SelectedCharacter;
import fr.emu129.application.port.in.item.InventoryResult;
import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.service.admin.AdminConsoleService;
import fr.emu129.application.service.admin.CombatCommands;
import fr.emu129.application.service.admin.ConsoleCommandRegistry;
import fr.emu129.application.service.admin.FightCommands;
import fr.emu129.application.service.admin.GiftCommands;
import fr.emu129.application.service.admin.LevelCommands;
import fr.emu129.application.service.admin.MapCommands;
import fr.emu129.application.service.admin.TravelCommands;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.game.LeaveGameService;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.game.TeleportService;
import fr.emu129.application.service.house.Homes;
import fr.emu129.application.service.inventory.Consumables;
import fr.emu129.application.service.inventory.ManageInventoryService;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.job.Jobs;
import fr.emu129.application.service.social.ExpressService;
import fr.emu129.application.service.social.KnownEmotes;
import fr.emu129.application.service.vitality.Energies;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Energy;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.LifeState;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemConditions;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.monster.MonsterGradeStats;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.monster.Resistances;
import fr.emu129.domain.scene.MapPopulator;
import fr.emu129.domain.spell.AreaOfEffect;
import fr.emu129.domain.spell.Spell;
import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.domain.spell.SpellLevel;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPosition;

/** Vie des personnages hors combat (régénération, pain, commande LIFE) et consultation des données de combat. */
class LifeAndCombatDataTest {

    private static final int MAP = 7411;
    private static final int BREAD = 468;
    private static final int HAT = 8243;
    private static final int LEMONADE = 8543;
    /** Niveau 1 : 50 points de vie au maximum. */
    private static final int MAX_LIFE = 50;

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
            new ItemTemplate(BREAD, "Pain d'Amakna", 33, ItemSuperType.CONSUMABLE, 1, 1, 15,
                    List.of(new ItemEffect(110, 10, 10))),
            new ItemTemplate(HAT, "Coiffe du Bouftou", 16, ItemSuperType.HAT, 1, 5, 1000,
                    List.of(new ItemEffect(110, 10, 10))),
            new ItemTemplate(LEMONADE, "Limonade d'Incarnam", 79, ItemSuperType.CONSUMABLE, 1, 1, 15,
                    List.of(new ItemEffect(110, 10, 10)), ItemConditions.parse("PL<16")));
    private final EnterGameService enterGame = new EnterGameService(maps, inventories, presence, events, characters,
            new MapPosition(MAP, 311));
    private final LeaveGameService leaveGame = new LeaveGameService(presence, events, lives);
    private final ExpressService express = new ExpressService(presence, lives,
            new KnownEmotes(presence, new InMemoryEmoteRepository(), inventories, List.of()));
    private final Spellbooks spellbooks = new Spellbooks(new InMemorySpellbookRepository(), new FixedBreeds());
    private final Progressions progressions = new Progressions(characters, presence, new FixedExperience(),
            spellbooks, inventories);
    private final ManageInventoryService manage = new ManageInventoryService(presence, inventories, templates,
            new Consumables(presence, lives, new Energies(characters, presence), progressions, spellbooks,
                    new Jobs(new InMemoryJobCatalog(), new InMemoryCharacterJobRepository(), presence, inventories, 1),
                    inventories,
                    new Gifts(templates, inventories, new SplittableRandom(1)),
                    new SavePoints(characters, new MapPosition(MAP, 311)),
                    new Homes(new InMemoryHouses(), new InMemoryOwnedHouses()),
                    new TeleportService(presence, maps, characters, events), maps, new SplittableRandom(1)));
    private final InMemoryMonsterRepository monsters = new InMemoryMonsterRepository();
    private final InMemoryCombatData combatData = new InMemoryCombatData();
    private final TravelCommands travel = new TravelCommands(
            new TeleportService(presence, maps, characters, events), maps);
    private final AdminConsoleService console = new AdminConsoleService(presence, travel, new ConsoleCommandRegistry(List.of(
            travel,
            new GiftCommands(new Gifts(templates, inventories, new SplittableRandom(1)), progressions),
            new LevelCommands(progressions),
            new CombatCommands(combatData, monsters, progressions, inventories, lives, new Energies(characters, presence)),
            new MapCommands(presence, maps, new MapPopulations(new InMemoryNpcRepository(), monsters,
                    new InMemoryTeleporters(), new MapPopulator(new SplittableRandom(1))),
                    new InMemoryNpcRepository(), monsters, new SplittableRandom(1)),
            new FightCommands(character -> false))));
    private final RecordingConnection connection = new RecordingConnection();
    private final PlayerCharacter admin;

    LifeAndCombatDataTest() {
        maps.saveAll(List.of(new GameMap(MAP, "v", "", 15, 17, new MapCoordinates(4, -19, 440),
                "HhGaeaaaaa".repeat(479))));
        admin = characters.add(new CharacterDraft(new AccountId(1), new CharacterName("Gardien"), Breed.IOP,
                Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(MAP, 100)));
        enterGame.enterGame(admin, connection, true);
        connection.received().clear();
    }

    private int life() {
        PlayerCharacter current = presence.find(admin.id()).orElseThrow().character();
        return inventories.sheetOf(current, inventories.of(admin.id())).characteristics().life();
    }

    private String console(String command) {
        ConsoleReply reply = console.execute(admin.id(), command);
        return String.join("\n", reply.lines().stream().map(ConsoleLine::text).toList());
    }

    @Test
    void lifeComesBackOnePointEveryTwoSecondsStandingAndEverySecondSitting() {
        console("LIFE 10");
        assertThat(life()).isEqualTo(10);

        clock.advance(Duration.ofSeconds(9));
        assertThat(life()).isEqualTo(14);

        express.useEmote(admin.id(), 1);
        assertThat(connection.received()).contains(new CharacterNotification.LifeRegenerationChanged(1000));
        clock.advance(Duration.ofSeconds(10));
        assertThat(life()).isEqualTo(24);

        express.useEmote(admin.id(), 1);
        assertThat(connection.received()).contains(new CharacterNotification.LifeRegenerationChanged(2000));
        clock.advance(Duration.ofMinutes(10));
        assertThat(life()).isEqualTo(MAX_LIFE);
    }

    @Test
    void lifeComesBackOutOfTheGameAtTheStandingRate() {
        console("LIFE 20");
        leaveGame.leaveGame(admin.id());
        clock.advance(Duration.ofSeconds(21));

        PlayerCharacter back = select().selectCharacter(new AccountId(1), admin.id()).orElseThrow().character();

        assertThat(back.lifeLost()).isEqualTo(MAX_LIFE - 30);
        assertThat(characters.findById(admin.id())).hasValueSatisfying(saved ->
                assertThat(saved.lifeLost()).isEqualTo(MAX_LIFE - 30));
        // Le repos est fini : une seconde sélection ne compte pas le même temps deux fois.
        clock.advance(Duration.ofSeconds(10));
        assertThat(select().selectCharacter(new AccountId(1), admin.id()).orElseThrow().character().lifeLost())
                .isEqualTo(MAX_LIFE - 30);
    }

    @Test
    void lifeOutOfTheGameStopsAtTheMaximum() {
        console("LIFE 20");
        leaveGame.leaveGame(admin.id());
        clock.advance(Duration.ofDays(3));

        assertThat(select().selectCharacter(new AccountId(1), admin.id()).orElseThrow().character().lifeLost())
                .isZero();
    }

    @Test
    void aPlayerWhoLeftDuringAFightDoesNotRest() {
        console("LIFE 20");
        presence.place(presence.find(admin.id()).orElseThrow().inFight(true));
        leaveGame.leaveGame(admin.id());
        clock.advance(Duration.ofMinutes(5));

        assertThat(select().selectCharacter(new AccountId(1), admin.id()).orElseThrow().character().lifeLost())
                .isEqualTo(MAX_LIFE - 20);
    }

    @Test
    void theLifeRegainedWhileAwayIsCounted() {
        console("LIFE 20");
        leaveGame.leaveGame(admin.id());
        clock.advance(Duration.ofSeconds(20));

        assertThat(select().selectCharacter(new AccountId(1), admin.id()).orElseThrow().restedLife()).isEqualTo(10);
        assertThat(select().selectCharacter(new AccountId(1), admin.id()).orElseThrow().restedLife()).isZero();
    }

    private SelectCharacterService select() {
        return selectWithRest(false);
    }

    private SelectCharacterService selectWithRest(boolean comfortable) {
        return new SelectCharacterService(characters, inventoryRepository, inventories, events, spellbooks,
                Optional.empty(), clock, character -> comfortable);
    }

    @Test
    void energyComesBackWhileAwayFasterInAComfortablePlace() {
        console("ENERGY 5000");
        leaveGame.leaveGame(admin.id());
        clock.advance(Duration.ofMinutes(90));
        SelectedCharacter back = select().selectCharacter(new AccountId(1), admin.id()).orElseThrow();
        assertThat(back.restedEnergy()).isEqualTo(90);
        assertThat(back.character().energy()).isEqualTo(Energy.of(5_090));

        characters.updateRestStart(admin.id(), Optional.of(clock.instant()));
        clock.advance(Duration.ofMinutes(60));
        assertThat(selectWithRest(true).selectCharacter(new AccountId(1), admin.id()).orElseThrow().restedEnergy())
                .isEqualTo(120);
        assertThat(characters.findById(admin.id()).orElseThrow().energy()).isEqualTo(Energy.of(5_210));
    }

    @Test
    void restDoesNotRaiseTheDead() {
        console("ENERGY 0");
        leaveGame.leaveGame(admin.id());
        clock.advance(Duration.ofDays(30));
        SelectedCharacter back = select().selectCharacter(new AccountId(1), admin.id()).orElseThrow();
        assertThat(back.restedEnergy()).isZero();
        assertThat(back.character().energy().state()).isEqualTo(LifeState.TOMB);
    }

    @Test
    void lifeRegainedIsSavedWhenLeaving() {
        console("LIFE 20");
        clock.advance(Duration.ofSeconds(20));

        leaveGame.leaveGame(admin.id());

        assertThat(characters.findById(admin.id())).hasValueSatisfying(saved ->
                assertThat(saved.lifeLost()).isEqualTo(MAX_LIFE - 30));
    }

    @Test
    void breadRestoresLifeAndIsEaten() {
        console("ITEM 468 2");
        console("LIFE 20");
        connection.received().clear();
        Item bread = inventoryRepository.load(admin.id()).items().getFirst();

        assertThat(manage.useItem(admin.id(), bread.id().value())).isEqualTo(new InventoryResult.Done());

        assertThat(life()).isEqualTo(30);
        assertThat(inventoryRepository.load(admin.id()).items()).singleElement()
                .extracting(Item::quantity).isEqualTo(1);
        assertThat(connection.received()).contains(new CharacterNotification.LifeRestored(10));
    }

    @Test
    void itemsAreUsedOnlyWhenTheirConditionsAreMet() {
        console("ITEM 8543");
        console("LIFE 20");
        Item lemonade = inventoryRepository.load(admin.id()).items().getFirst();
        console("LEVEL 20");

        assertThat(manage.useItem(admin.id(), lemonade.id().value()))
                .isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.CONDITIONS_NOT_MET));
        assertThat(inventoryRepository.load(admin.id()).items()).singleElement()
                .extracting(Item::quantity).isEqualTo(1);
    }

    @Test
    void onlySingleUseItemsCanBeUsed() {
        console("ITEM 8243");
        Item hat = inventoryRepository.load(admin.id()).items().getFirst();

        assertThat(manage.useItem(admin.id(), hat.id().value()))
                .isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.NOT_USABLE));
        assertThat(manage.useItem(admin.id(), 999))
                .isEqualTo(new InventoryResult.Refused(InventoryResult.Reason.UNKNOWN_ITEM));
    }

    @Test
    void lifeCommandIsBoundedByMaximumLife() {
        assertThat(console("LIFE 9999")).contains("50 / 50");
        assertThat(console("LIFE 1")).contains("1 / 50");
        assertThat(console("LIFE MAX")).contains("50 / 50");
        assertThat(console("LIFE 0")).startsWith("Usage");
        assertThat(console("LIFE 10 Personne")).contains("Aucun personnage");
    }

    @Test
    void spellCommandDescribesALevel() {
        AreaOfEffect circle = new AreaOfEffect('C', 1);
        combatData.save(new Spell(141, "Pression", List.of(
                new SpellLevel(141, 1, 1, 5, new SpellLevel.CastRange(1, 2, false, false, true, false), 40, 100,
                        false, new SpellLevel.CastLimits(0, 0, 0),
                        List.of(new SpellEffect(97, 5, 9, 0, 0, 0, "1d5+4", circle)),
                        List.of(new SpellEffect(97, 7, 11, 0, 0, 0, "1d5+6", circle)), Set.of(), Set.of(18)))));

        String reply = console("SPELL 141");

        assertThat(reply).contains("Pression (141), niveau 1/1", "5 PA, portée 1 à 2", "coup critique 1/40",
                "Effet 97 : 5 à 9 (1d5+4), zone C1", "Critique 97 : 7 à 11", "états interdits 18");
        assertThat(console("SPELL 141 2")).contains("niveaux 1 à 1");
        assertThat(console("SPELL 1")).contains("Aucun sort");
        assertThat(console("SPELL Pression")).startsWith("Usage");
    }

    @Test
    void monsterCommandListsGradesAndDetailsOne() {
        monsters.saveMonsters(List.of(new MonsterTemplate(36, "Bouftou", 1566, MonsterTemplate.DEFAULT_COLORS,
                List.of(1, 2))));
        combatData.save(new Spell(2000, "Morsure du Bouftou", List.of()));
        combatData.save(36, List.of(grade(1, 30), grade(2, 40)));

        assertThat(console("MOBINFO 36")).contains("Bouftou (36) : 2 grades",
                "grade 2 (niveau 2) : 40 PV, 5 PA, 2 PM");
        assertThat(console("MOBINFO 36 1")).contains("Force 80", "terre 0 %, feu -12 %",
                "Morsure du Bouftou (2000) niv. 1");
        assertThat(console("MOBINFO 36 3")).contains("grades 1 à 2");
        assertThat(console("MOBINFO 999")).contains("Aucun monstre");
    }

    private static MonsterGradeStats grade(int grade, int life) {
        return new MonsterGradeStats(36, grade, grade, life, 5, 2, 1, 5 * grade,
                new MonsterGradeStats.MonsterCharacteristics(80, 60, 80, 80, 70),
                new Resistances(25, 0, -12, 6, -50, 15, 15), List.of(new MonsterGradeStats.MonsterSpell(2000, grade)));
    }
}
