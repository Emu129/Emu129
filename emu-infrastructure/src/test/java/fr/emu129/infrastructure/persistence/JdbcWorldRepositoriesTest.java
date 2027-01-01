package fr.emu129.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;

import fr.emu129.application.port.out.EncyclopediaSource;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.bot.BotZone;
import fr.emu129.domain.character.BoostCosts;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.BreedProgression;
import fr.emu129.domain.character.Characteristic;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.fight.EffectKind;
import fr.emu129.domain.fight.FightGrid;
import fr.emu129.domain.fight.FightPlaces;
import fr.emu129.domain.guild.GuildEstate;
import fr.emu129.domain.house.House;
import fr.emu129.domain.item.Incarnation;
import fr.emu129.domain.item.ItemConditions;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemSet;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.PetDiet;
import fr.emu129.domain.item.PetFood;
import fr.emu129.domain.item.Pets;
import fr.emu129.domain.item.SpellModifierEffect;
import fr.emu129.domain.item.UseAction;
import fr.emu129.domain.item.WeaponStats;
import fr.emu129.domain.job.ForgePotion;
import fr.emu129.domain.job.ForgeRune;
import fr.emu129.domain.job.JobSkill;
import fr.emu129.domain.job.Recipe;
import fr.emu129.domain.monster.Aggression;
import fr.emu129.domain.monster.ArchmonsterZone;
import fr.emu129.domain.monster.DropCondition;
import fr.emu129.domain.monster.FixedMonsterGroup;
import fr.emu129.domain.monster.MapMonsterRules;
import fr.emu129.domain.monster.MonsterGrade;
import fr.emu129.domain.monster.MonsterGradeStats;
import fr.emu129.domain.monster.MonsterLoot;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.monster.Resistances;
import fr.emu129.domain.monster.SummonedMonster;
import fr.emu129.domain.npc.AnswerAction;
import fr.emu129.domain.npc.DialogParameter;
import fr.emu129.domain.npc.DialogPassage;
import fr.emu129.domain.npc.NpcAnswer;
import fr.emu129.domain.npc.NpcBarter;
import fr.emu129.domain.npc.NpcQuestion;
import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.npc.NpcTemplate;
import fr.emu129.domain.quest.CityQuest;
import fr.emu129.domain.quest.ObjectiveType;
import fr.emu129.domain.quest.OrderQuest;
import fr.emu129.domain.quest.Quest;
import fr.emu129.domain.quest.QuestGreeting;
import fr.emu129.domain.quest.QuestObjective;
import fr.emu129.domain.quest.QuestReward;
import fr.emu129.domain.quest.QuestStep;
import fr.emu129.domain.scene.SceneryTouch;
import fr.emu129.domain.scene.Teleporter;
import fr.emu129.domain.social.GearEmote;
import fr.emu129.domain.spell.AreaOfEffect;
import fr.emu129.domain.spell.EffectTargets;
import fr.emu129.domain.spell.Spell;
import fr.emu129.domain.spell.SpellAnimation;
import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.domain.spell.SpellLevel;
import fr.emu129.domain.world.Dungeon;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.Gate;
import fr.emu129.domain.world.HouseDoor;
import fr.emu129.domain.world.MapCapabilities;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.MapPlace;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.MazeDoor;
import fr.emu129.domain.world.Orientation;
import fr.emu129.domain.world.PhoenixStatue;
import fr.emu129.domain.world.ReadableDocument;
import fr.emu129.domain.world.Skill;
import fr.emu129.infrastructure.lang.LangSource;

/** Les migrations de la base monde (schéma et contenu) et les dépôts qui la lisent, sur une vraie base SQLite. */
class JdbcWorldRepositoriesTest {

    private static final int ASTRUB_START = 7411;

    @TempDir
    static Path directory;

    private static JdbcTemplate jdbc;
    private static JdbcMapRepository maps;
    private static TransactionTemplate transaction;

    @BeforeAll
    static void migrateDatabase() {
        SQLiteConfig config = new SQLiteConfig();
        config.enforceForeignKeys(true);
        SQLiteDataSource dataSource = new SQLiteDataSource(config);
        dataSource.setUrl("jdbc:sqlite:" + directory.resolve("world.db"));
        Flyway.configure().dataSource(dataSource).locations("classpath:db/world").load().migrate();
        jdbc = new JdbcTemplate(dataSource);
        transaction = new TransactionTemplate(new DataSourceTransactionManager(dataSource));
        maps = new JdbcMapRepository(jdbc, transaction);
    }

    @Test
    void contentRespectsEveryForeignKey() {
        assertThat(jdbc.queryForList("PRAGMA foreign_key_check")).isEmpty();
    }

    @Test
    void readsMapsWithTheirZones() {
        assertThat(maps.count()).isGreaterThan(5000);
        GameMap start = maps.findById(ASTRUB_START).orElseThrow();
        assertThat(start.cellCount()).isEqualTo(479);
        assertThat(start.key()).isNotEmpty();

        MapPlace place = maps.findPlace(ASTRUB_START).orElseThrow();
        assertThat(place.area()).isEqualTo("Astrub");
        assertThat(place.superArea()).isEqualTo("Continent Amaknien");
    }

    @Test
    void readsFightPlacesOnWalkableCells() {
        FightPlaces places = maps.findFightPlaces(5).orElseThrow();
        MapLayout layout = MapLayout.of(maps.findById(5).orElseThrow());

        assertThat(places.challengers()).isNotEmpty().allMatch(layout::isWalkable);
        assertThat(places.defenders()).isNotEmpty().allMatch(layout::isWalkable);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM map_fight_places", Integer.class)).isGreaterThan(4000);
        assertThat(maps.findFightPlaces(-1)).isEmpty();
    }

    @Test
    void aWalledOffStartingCellIsReplaced() {
        int walled = 268;
        MapLayout layout = MapLayout.of(maps.findById(4272).orElseThrow());
        FightPlaces stored = maps.findFightPlaces(4272).orElseThrow();
        FightPlaces places = stored.standableOn(layout);

        assertThat(stored.defenders()).contains(walled);
        assertThat(places.defenders()).hasSameSizeAs(stored.defenders()).doesNotContain(walled);
        assertThat(new FightGrid(layout).zoneOf(places.challengers().getFirst()))
                .containsAll(places.challengers()).containsAll(places.defenders());
    }

    @Test
    void sameCoordinatesExistInIncarnamAndOnTheContinent() {
        List<MapPlace> places = maps.findPlacesAt(-4, 3);

        assertThat(places).extracting(MapPlace::area).contains("Incarnam");
        assertThat(places).extracting(MapPlace::superArea).contains("Zone de départ", "Continent Amaknien");
        assertThat(places.stream().filter(found -> found.isIn("incarnam")))
                .allMatch(found -> found.area().equals("Incarnam"));
    }

    @Test
    void updatesTheVersionKeyAndCellsOfAMap() {
        GameMap original = maps.findById(ASTRUB_START + 1).orElseThrow();
        GameMap updated = new GameMap(original.id(), "0801010101", "", original.width(), original.height(),
                original.coordinates(), original.cellData());

        maps.updateAll(List.of(updated));

        assertThat(maps.findById(original.id())).contains(updated);
        assertThat(jdbc.queryForObject("SELECT cipher_key FROM maps WHERE id = ?", String.class, original.id())).isNull();
        maps.updateAll(List.of(original));
    }

    @Test
    void readsInteractiveObjectsAndSkillsFromTheClient() {
        JdbcInteractiveObjectRepository objects = new JdbcInteractiveObjectRepository(jdbc);
        assertThat(objects.findTypeOfGraphic(7519)).as("well").contains(84);
        assertThat(objects.findTypeOfGraphic(1)).isEmpty();
        assertThat(objects.findSkill(102)).contains(new Skill(102, 84, Skill.BASIC_JOB_ID));
        assertThat(objects.findSkill(6)).hasValueSatisfying(cutAsh -> assertThat(cutAsh.requiresJob()).isTrue());
    }

    @Test
    void readsTheHousesTheirRoomsAndTheirDoors() {
        JdbcHouseRepository houses = new JdbcHouseRepository(jdbc);
        HouseDoor door = new HouseDoor(new MapPosition(30, 309), 68, Optional.of(new MapPosition(1524, 370)));
        assertThat(houses.findDoorsOn(30)).containsExactly(door);
        assertThat(houses.findDoors(68)).containsExactly(door);
        assertThat(houses.find(68)).contains(new House(68, 100_000));
        assertThat(houses.findByRoom(1524)).contains(new House(68, 100_000));
        assertThat(houses.findByRoom(30)).isEmpty();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM house_doors WHERE inside_map_id IS NULL", Integer.class))
                .as("doors that open on nothing").isZero();
        assertThat(jdbc.queryForObject("""
                SELECT COUNT(*) FROM house_doors d LEFT JOIN house_maps m ON m.map_id = d.inside_map_id
                WHERE m.house_id IS NULL OR m.house_id <> d.house_id""", Integer.class))
                .as("doors that open on another house").isZero();
        assertThat(new JdbcItemTemplateRepository(jdbc).findUseActions(2542)).as("Potion de Foyer")
                .containsExactly(new UseAction.ReturnHome());
        assertThat(new JdbcItemTemplateRepository(jdbc).findUseActions(8883)).as("Potion de Foyer de Guilde")
                .containsExactly(new UseAction.OpenGuildEstates(GuildEstate.HOUSES));
        assertThat(new JdbcItemTemplateRepository(jdbc).findUseActions(9035)).as("Potion d'enclos de Guilde")
                .containsExactly(new UseAction.OpenGuildEstates(GuildEstate.MOUNT_PARKS));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM mount_parks WHERE price = 0", Integer.class))
                .as("the public parks").isEqualTo(12);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM mount_parks WHERE price > 0", Integer.class))
                .as("the parks a guild can buy").isEqualTo(437);
    }

    @Test
    void housesNeededByEveryoneAreNotForSale() {
        assertThat(jdbc.queryForList("""
                SELECT DISTINCT h.id FROM houses h JOIN house_maps m ON m.house_id = h.id
                WHERE h.price > 0 AND m.map_id IN (
                    SELECT map_id FROM npc_placements UNION SELECT map_id FROM quest_objective_maps
                    UNION SELECT map_id FROM map_monster_spawns UNION SELECT map_id FROM fixed_monster_groups)""",
                Integer.class)).as("a locked door would stop everyone from reaching them").isEmpty();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM houses WHERE price > 0", Integer.class)).isEqualTo(1006);
    }

    @Test
    void gameMastersEditFightPlacesAndExitsOfAMap() {
        FightPlaces original = maps.findFightPlaces(5).orElseThrow();
        try {
            maps.saveFightPlaces(5, new FightPlaces(List.of(228), List.of(354, 339)));
            assertThat(maps.findFightPlaces(5)).hasValue(new FightPlaces(List.of(228), List.of(354, 339)));
            maps.saveFightPlaces(5, new FightPlaces(List.of(), List.of()));
            assertThat(maps.findFightPlaces(5)).isEmpty();
        } finally {
            maps.saveFightPlaces(5, original);
        }

        JdbcTeleporterRepository exits = new JdbcTeleporterRepository(jdbc);
        MapPosition cell = new MapPosition(ASTRUB_START, 1);
        assertThat(exits.findAt(cell)).as("no exit there before the test").isEmpty();
        exits.save(new Teleporter(cell, new MapPosition(ASTRUB_START, 300)));
        exits.save(new Teleporter(cell, new MapPosition(ASTRUB_START, 311)));
        assertThat(exits.findAt(cell)).hasValue(new Teleporter(cell, new MapPosition(ASTRUB_START, 311)));
        Teleporter guarded = new Teleporter(cell, new MapPosition(ASTRUB_START, 311),
                List.of(new Teleporter.Toll(997, "Noix de Kokoko", 2, true)));
        exits.save(guarded);
        assertThat(exits.findAt(cell)).hasValue(guarded);
        assertThat(exits.findOnMap(ASTRUB_START)).contains(guarded);
        exits.remove(cell);
        assertThat(exits.findAt(cell)).isEmpty();
    }

    @Test
    void readsItemSetsFromTheClient() {
        JdbcItemTemplateRepository templates = new JdbcItemTemplateRepository(jdbc);

        assertThat(templates.findSet(1)).hasValueSatisfying(set -> {
            assertThat(set.name()).isEqualTo("Panoplie du Bouftou");
            assertThat(set.templateIds()).hasSize(7).contains(2411);
        });
        assertThat(templates.findSetsNamed("VEGETATIF")).extracting(ItemSet::name)
                .containsExactly("Panoplie Végétatif");
        assertThat(templates.findSet(-1)).isEmpty();
        assertThat(templates.findSetsContaining(2411)).extracting(ItemSet::id).containsExactly(1);
        assertThat(templates.findSetsContaining(-1)).isEmpty();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM item_sets", Integer.class)).isEqualTo(154);
    }

    @Test
    void someWeaponsTransformTheirBearer() {
        List<Incarnation> incarnations = new JdbcIncarnationRepository(jdbc).findAll();

        assertThat(incarnations).hasSize(20).allSatisfy(incarnation ->
                assertThat(incarnation.experience().size()).isEqualTo(Incarnation.MAX_LEVEL));
        assertThat(incarnations.getFirst().spellIds()).containsExactly(1283, 1284, 1285, 1286, 1287);
        assertThat(incarnations.getFirst().experience().floorsByLevel()).containsEntry(2, 600L)
                .containsEntry(50, 319_000L);
        Incarnation lastBandit = incarnations.stream()
                .filter(incarnation -> incarnation.weaponTemplateId() == 10133).findFirst().orElseThrow();
        assertThat(lastBandit.spellIds()).hasSize(20).endsWith(1620);
        assertThat(lastBandit.experience().floorsByLevel()).containsEntry(50, 1_237_750L);
        assertThat(incarnations.get(incarnations.size() - 2).spellIds()).hasSize(20).startsWith(1921).endsWith(1925);
        assertThat(incarnations.getLast().spellIds()).as("the sword of Hyrkul")
                .containsExactly(101080, 101081, 101082, 101084, 101085, 101077);
        assertThat(incarnations.getLast().body()).as("lent with the life of Hyrkul").isPresent();
        assertThat(incarnations.getFirst().body()).isEmpty();
    }

    @Test
    void everySpellOfAnIncarnationOrAMonsterSummonsAKnownCreature() {
        assertThat(jdbc.queryForList("""
                SELECT s.name FROM spell_effects e JOIN spells s ON s.id = e.spell_id
                WHERE e.effect_id IN (181, 185)
                  AND NOT EXISTS (SELECT 1 FROM monster_grades g WHERE g.monster_id = e.param_1 AND g.grade = e.param_2)
                  AND (e.spell_id IN (SELECT i.spell_id FROM incarnation_spells i)
                    OR EXISTS (SELECT 1 FROM monster_grade_spells m WHERE m.spell_id = e.spell_id
                                                                     AND m.spell_level = e.grade))
                """, String.class)).isEmpty();
    }

    @Test
    void everyItemOfTheClientIsInTheWorld() {
        JdbcItemTemplateRepository templates = new JdbcItemTemplateRepository(jdbc);

        assertThat(templates.findById(10622)).hasValueSatisfying(sword -> {
            assertThat(sword.name()).isEqualTo("Epée de Grüt");
            assertThat(sword.superType()).isEqualTo(ItemSuperType.WEAPON);
            assertThat(sword.effects()).isNotEmpty();
        });
        assertThat(jdbc.queryForList("""
                SELECT s.name FROM item_sets s WHERE NOT EXISTS (SELECT 1 FROM item_set_items i WHERE i.set_id = s.id)
                """, String.class)).isEmpty();
        assertThat(jdbc.queryForList("""
                SELECT i.name FROM recipe_ingredients r JOIN item_templates i ON i.id = r.item_template_id
                WHERE NOT EXISTS (SELECT 1 FROM item_templates g WHERE g.id = r.ingredient_template_id)
                """, String.class)).isEmpty();
    }

    @Test
    void classItemsKeepTheValueOfTheirSpellBonuses() {
        JdbcItemTemplateRepository templates = new JdbcItemTemplateRepository(jdbc);

        // Casque Keutumedi : +25 aux CC sur le sort 145, +1 de portée sur le sort 141
        assertThat(templates.findById(8619).orElseThrow().effects()).contains(
                SpellModifierEffect.of(287, 145, 25), SpellModifierEffect.of(281, 141, 1));
    }

    @Test
    void readsMapExitsAndZaaps() {
        JdbcTeleporterRepository exits = new JdbcTeleporterRepository(jdbc);
        List<Teleporter> fromStart = exits.findOnMap(ASTRUB_START);

        assertThat(fromStart).isNotEmpty();
        assertThat(exits.findAt(fromStart.getFirst().location())).contains(fromStart.getFirst());
        assertThat(new JdbcZaapRepository(jdbc).count()).isEqualTo(34);
    }

    @ParameterizedTest
    @EnumSource(BotZone.class)
    void botsFindTheirWayIntoEveryZone(BotZone zone) {
        JdbcTeleporterRepository exits = new JdbcTeleporterRepository(jdbc);
        assertThat(zone.gates()).as("maps of this zone, with another one beside them").allSatisfy(gate -> {
            assertThat(maps.findAreaId(gate)).hasValue(zone.areaId());
            MapCoordinates here = maps.findById(gate).orElseThrow().coordinates();
            assertThat(exits.findOnMap(gate)).anyMatch(exit -> {
                MapCoordinates there = maps.findById(exit.destination().mapId()).orElseThrow().coordinates();
                return Math.abs(here.x() - there.x()) + Math.abs(here.y() - there.y()) == 1;
            });
        });
        assertThat(zone.gates().isEmpty() && new JdbcZaapRepository(jdbc).findAll().stream()
                .noneMatch(zaap -> maps.findAreaId(zaap.mapId()).equals(OptionalInt.of(zone.areaId())))).isFalse();
    }

    @Test
    void dutyFreeZaapLeadsOneWayToEveryOtherZaap() {
        JdbcZaapRepository zaaps = new JdbcZaapRepository(jdbc);

        assertThat(zaaps.findOneWayFrom(10114)).hasSize(33).doesNotHaveDuplicates()
                .extracting(zaap -> maps.findPlace(zaap.mapId()).orElseThrow().superArea())
                .containsOnly("Continent Amaknien", "Zone de départ");
        assertThat(zaaps.findAll()).filteredOn(zaap -> zaap.mapId() != 10114)
                .as("no way back").allMatch(zaap -> zaaps.findOneWayFrom(zaap.mapId()).isEmpty());
    }

    @Test
    void booksPostersAndSignsHaveTheirDocument() {
        JdbcDocumentRepository documents = new JdbcDocumentRepository(jdbc);

        assertThat(documents.findOnMap(7460)).as("the posts of the prison of Astrub").hasSize(14)
                .containsEntry(330, new ReadableDocument(148, "2509111438", OptionalInt.of(1186)))
                .containsEntry(119, new ReadableDocument(61, "0802081743", OptionalInt.of(29)))
                .containsEntry(234, new ReadableDocument(71, "0706251229", OptionalInt.empty()));
        assertThat(documents.findOnMap(7411)).hasSize(1);
        assertThat(documents.findOnMap(1)).isEmpty();
        assertThat(new JdbcItemTemplateRepository(jdbc).findUseActions(1512)).containsExactly(
                new UseAction.ReadDocument(new ReadableDocument(17, "0707021529", OptionalInt.empty())));
    }

    @Test
    void phoenixStatuesStandOnTheirMaps() {
        List<PhoenixStatue> statues = new JdbcPhoenixStatueRepository(jdbc).findAll();
        assertThat(statues).hasSize(25);
        assertThat(statues.stream().filter(statue -> statue.arrival().isPresent())).hasSize(17)
                .allMatch(statue -> statue.arrival().orElseThrow().mapId() == statue.position().mapId());
    }

    @Test
    void leversAndPlatesOpenGates() {
        Map<Integer, Gate> gates = new JdbcGateRepository(jdbc).findAll().stream()
                .collect(Collectors.toMap(Gate::id, Function.identity()));
        MapPosition kwakLever = new MapPosition(2017, 181);
        assertThat(gates.values().stream().filter(gate -> gate.levers().contains(kwakLever))).singleElement()
                .satisfies(gate -> {
                    assertThat(gate.doors()).containsExactly(new MapPosition(2017, 192));
                    assertThat(gate.conditions()).hasSize(5);
                    assertThat(gate.opening()).isEqualTo(Duration.ofSeconds(30));
                });
        assertThat(gates.values().stream().filter(gate -> gate.maze().isPresent())).as("the maze of the Minotoror")
                .hasSize(60).allMatch(gate -> gate.doors().size() == 2 && gate.conditions().isEmpty());
        assertThat(gates.values().stream().flatMap(gate -> gate.conditions().stream())
                .filter(condition -> condition.occupant() == Gate.Occupant.MONSTERS)).singleElement()
                .satisfies(condition -> assertThat(condition.cells()).hasSize(4));
    }

    @Test
    void anyPlateOpensTheIncarnamDungeonGate() {
        assertThat(new JdbcGateRepository(jdbc).findAll().stream().filter(gate -> gate.opensBySteppingOn(10352)))
                .singleElement().satisfies(gate -> {
                    assertThat(gate.passages()).containsExactly(new MapPosition(10352, 98));
                    assertThat(gate.opening()).isEqualTo(Duration.ofSeconds(30));
                    assertThat(gate.conditions()).as("a single player is enough").singleElement()
                            .satisfies(condition -> assertThat(condition.cells()).containsExactlyInAnyOrder(
                                    new MapPosition(10352, 299), new MapPosition(10352, 327),
                                    new MapPosition(10352, 355)));
                });
    }

    @Test
    void someSceneryOnlyHasToBeTouched() {
        JdbcSceneryTouchRepository touches = new JdbcSceneryTouchRepository(jdbc);
        assertThat(touches.findAt(new MapPosition(2109, 432))).get().isInstanceOfSatisfying(SceneryTouch.Travel.class,
                travel -> assertThat(travel.passage().describeTolls()).isEqualTo("1 Clef du Donjon des Squelettes"));
        assertThat(touches.findAt(new MapPosition(6840, 309))).contains(new SceneryTouch.ReturnToSavedPosition());
        assertThat(touches.findAt(new MapPosition(2067, 340)))
                .contains(new SceneryTouch.Fight(new SummonedMonster(272, 1)));
        assertThat(touches.findAt(new MapPosition(ASTRUB_START, 1))).isEmpty();
    }

    @Test
    void plinthsAndGearGiveEmotes() {
        JdbcSceneryTouchRepository touches = new JdbcSceneryTouchRepository(jdbc);
        assertThat(touches.findAt(new MapPosition(2047, 282))).contains(new SceneryTouch.TeachEmote(5));
        JdbcGearExpressionRepository gear = new JdbcGearExpressionRepository(jdbc);
        assertThat(gear.emotes()).extracting(GearEmote::emoteId).containsExactly(7, 21, 23);
        assertThat(gear.emotes()).contains(new GearEmote(21, Set.of(8067, 8068, 8069, 8070, 8071), 5));
        assertThat(gear.titlesByTemplate()).containsEntry(10906, 20).containsEntry(10054, 2);
    }

    @Test
    void theTroolFairSellsRodsAndGivesLots() {
        JdbcNpcRepository npcs = new JdbcNpcRepository(jdbc);
        assertThat(npcs.findAnswer(1303).orElseThrow().actions()).anyMatch(AnswerAction.Pay.class::isInstance)
                .contains(new AnswerAction.GiveItem(6661, 1));
        assertThat(npcs.findAnswer(1334).orElseThrow().actions())
                .anyMatch(action -> action instanceof AnswerAction.GiveOneOf draw && draw.lots().size() == 4)
                .endsWith(new AnswerAction.AskQuestion(1669));
    }

    @Test
    void housesAndTavernsAreComfortable() {
        JdbcRestPlaceRepository places = new JdbcRestPlaceRepository(jdbc);
        int insideOfAHouse = jdbc.queryForObject("SELECT MIN(inside_map_id) FROM house_doors", Integer.class);
        int pinchautTavern = 5867;
        assertThat(places.isComfortable(insideOfAHouse)).isTrue();
        assertThat(places.isComfortable(pinchautTavern)).isTrue();
        assertThat(places.isComfortable(ASTRUB_START)).isFalse();
    }

    @Test
    void zaapisLeadToEveryMapOfTheirCity() {
        JdbcZaapiRepository zaapis = new JdbcZaapiRepository(jdbc);
        int bakersOfBonta = 2221;
        int bankOfBrakmar = 5332;

        assertThat(zaapis.findInCityOf(bakersOfBonta)).hasSize(38).contains(
                zaapis.findOnMap(bakersOfBonta).orElseThrow());
        assertThat(zaapis.findInCityOf(bankOfBrakmar)).hasSize(37)
                .doesNotContainAnyElementsOf(zaapis.findInCityOf(bakersOfBonta));
        assertThat(zaapis.findOnMap(ASTRUB_START)).isEmpty();
        assertThat(zaapis.findInCityOf(ASTRUB_START)).isEmpty();
    }

    @Test
    void readsNpcsWithNamesAccessoriesAndDialogs() {
        JdbcNpcRepository npcs = new JdbcNpcRepository(jdbc);
        NpcTemplate hersa = npcs.findTemplates(Set.of(192)).get(192);

        assertThat(hersa.name()).startsWith("Hersa Griffe Sombre");
        assertThat(hersa.accessories()).isEqualTo("5fa,2bf,309,0,0");
        assertThat(hersa.tertiaryColor()).isEqualTo(NpcTemplate.DEFAULT_COLOR);
        assertThat(hersa.talks()).isTrue();
        assertThat(npcs.countSpawns()).isGreaterThan(400);

        assertThat(npcs.findQuestion(318).orElseThrow().parameters()).containsExactly(DialogParameter.BANK_COST);
        assertThat(npcs.findQuestion(318).orElseThrow().answers()).contains(259);
        assertThat(npcs.findAnswer(259).orElseThrow().actions()).containsExactly(new AnswerAction.OpenBank());
        assertThat(npcs.findAnswer(605).orElseThrow().actions())
                .contains(new AnswerAction.Teleport(new MapPosition(1856, 226)));
        assertThat(npcs.findQuestion(-5)).isEmpty();
    }

    @Test
    void noNpcIsHiddenByAMapExit() {
        assertThat(jdbc.queryForList("""
                SELECT p.template_id FROM npc_placements p
                JOIN map_exits e ON e.map_id = p.map_id AND e.cell_id = p.cell_id""", Integer.class)).isEmpty();
    }

    @Test
    void noAnswerClosesTheDialogBeforeItsOtherEffects() {
        assertThat(jdbc.queryForList("""
                SELECT closing.answer_id FROM dialog_answer_effects closing
                JOIN dialog_answer_effects later
                    ON later.answer_id = closing.answer_id AND later.position > closing.position
                WHERE closing.effect = 'CLOSE'""", Integer.class)).isEmpty();
    }

    @Test
    void npcDialogsAreCompletedFromPublicSources() {
        // EMU129-7 : Bowisse propose aussi de parler de l'ordre du cul botté, qui enchaîne sur sa question.
        JdbcNpcRepository npcs = new JdbcNpcRepository(jdbc);

        assertThat(npcs.findQuestion(29).orElseThrow().answers()).contains(81, 82, 326, 377);
        assertThat(npcs.findAnswer(81).orElseThrow().actions()).containsExactly(new AnswerAction.AskQuestion(85));
        assertThat(npcs.findQuestion(85).orElseThrow().answers()).contains(630);
    }

    @Test
    void bothCitiesRecruitAndTheClerkSetsDesertersFree() {
        JdbcNpcRepository npcs = new JdbcNpcRepository(jdbc);

        assertThat(npcs.findAnswer(664).orElseThrow().actions()).containsExactly(
                new AnswerAction.Pay(0, List.of(new DialogPassage.RequiredItem(42, 10, true)), OptionalInt.empty(),
                        OptionalInt.empty()),
                new AnswerAction.JoinAlignment(Alignment.BONTA), new AnswerAction.AskQuestion(920));
        assertThat(npcs.findAnswer(728).orElseThrow().actions())
                .contains(new AnswerAction.JoinAlignment(Alignment.BRAKMAR));
        assertThat(npcs.findQuestion(811).orElseThrow().conditionsOf(728).expression()).isEqualTo("Ps=0");
        assertThat(npcs.findSpawnsOn(6167)).anyMatch(spawn -> spawn.templateId() == 183);

        NpcQuestion clerk = npcs.findQuestion(5516).orElseThrow();
        assertThat(clerk.redirects()).extracting(NpcQuestion.Redirect::questionId)
                .containsExactly(5517, 5518, 5519, 5520);
        assertThat(npcs.findAnswer(4655).orElseThrow().actions())
                .startsWith(new AnswerAction.JoinAlignment(Alignment.NEUTRAL));
    }

    @Test
    void aMasterTeachesEveryJobAndTakesThePriceOfTheTraining() {
        JdbcNpcRepository npcs = new JdbcNpcRepository(jdbc);
        Set<Integer> taught = new HashSet<>();
        Set<Integer> seen = new HashSet<>();
        Deque<Integer> questions = new ArrayDeque<>(jdbc.queryForList("""
                SELECT t.greeting_question_id FROM npc_templates t JOIN npc_placements p ON p.template_id = t.id
                WHERE t.greeting_question_id IS NOT NULL UNION SELECT question_id FROM npc_map_greetings""", Integer.class));
        while (!questions.isEmpty()) {
            int question = questions.pop();
            if (!seen.add(question)) {
                continue;
            }
            for (int answer : npcs.findQuestion(question).orElseThrow().answers()) {
                npcs.findAnswer(answer).map(NpcAnswer::actions).orElse(List.of()).forEach(action -> {
                    if (action instanceof AnswerAction.AskQuestion next) {
                        questions.push(next.questionId());
                    } else if (action instanceof AnswerAction.LearnJob job) {
                        taught.add(job.jobId());
                    }
                });
            }
        }
        assertThat(jdbc.queryForList("SELECT id FROM jobs", Integer.class)).allMatch(taught::contains);

        assertThat(npcs.findAnswer(2773).orElseThrow().actions()).containsExactly(new AnswerAction.LearnJob(65),
                new AnswerAction.Pay(0, List.of(new DialogPassage.RequiredItem(459, 20, true),
                        new DialogPassage.RequiredItem(7657, 15, true)), OptionalInt.empty(), OptionalInt.empty()),
                new AnswerAction.AskQuestion(3153));
        assertThat(npcs.findAnswer(2008).orElseThrow().actions()).containsExactly(new AnswerAction.AskQuestion(2387));
    }

    @Test
    void npcsStandOnFreeWalkableCellsAndPointToPlaces() {
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM npc_placements", Integer.class)).isGreaterThan(880);
        for (MapPosition npc : jdbc.query("""
                SELECT map_id, cell_id FROM npc_placements WHERE template_id IN (87, 93, 99, 164, 256, 783, 925)""",
                (row, rowNumber) -> new MapPosition(row.getInt("map_id"), row.getInt("cell_id")))) {
            assertThat(MapLayout.of(maps.findById(npc.mapId()).orElseThrow()).isWalkable(npc.cellId())).isTrue();
        }
        int guide = jdbc.queryForObject("SELECT MIN(answer_id) FROM dialog_answer_compasses", Integer.class);
        assertThat(new JdbcNpcRepository(jdbc).findAnswer(guide).orElseThrow().actions())
                .hasAtLeastOneElementOfType(AnswerAction.PointCompass.class);
    }

    @Test
    void npcsMovedOffBlockedCellsStandOnWalkableCells() {
        // EMU129-7 : les PNJ placés depuis StarLoco sur une cellule non praticable sont décalés à côté.
        List<Map<String, Object>> placements = jdbc.queryForList("""
                SELECT map_id, cell_id FROM npc_placements WHERE template_id IN (38, 40, 41, 43, 47, 1220)""");
        assertThat(placements).hasSize(6).allSatisfy(placement -> {
            int mapId = ((Number) placement.get("map_id")).intValue();
            MapLayout layout = MapLayout.of(maps.findById(mapId).orElseThrow());
            assertThat(layout.isWalkable(((Number) placement.get("cell_id")).intValue())).isTrue();
        });
    }

    @Test
    void dutyFreeSellersWearSomethingVisible() {
        // Vendeurs créés pour le Duty Free (2000 et plus) : sans coiffe, cape, familier ni bouclier, ils apparaissent
        // nus (l'arme ne se voit pas sur le personnage). Les PNJ officiels restent comme sur l'officiel.
        List<String> naked = jdbc.queryForList("""
                SELECT DISTINCT t.name FROM npc_templates t JOIN npc_placements p ON p.template_id = t.id
                WHERE t.id >= 2000 AND COALESCE(t.hat_gfx, 0) = 0 AND COALESCE(t.cape_gfx, 0) = 0
                  AND COALESCE(t.pet_gfx, 0) = 0 AND COALESCE(t.shield_gfx, 0) = 0""", String.class);
        assertThat(naked).isEmpty();

        NpcTemplate bowSeller = new JdbcNpcRepository(jdbc).findTemplates(Set.of(2000)).get(2000);
        assertThat(bowSeller.accessories()).isEqualTo("58,21bc,2e8,0,0");
    }

    @Test
    void dungeonsChainTheirRoomsFromTheGatekeeper() {
        JdbcDungeonRepository dungeons = new JdbcDungeonRepository(jdbc);
        JdbcNpcRepository npcs = new JdbcNpcRepository(jdbc);
        // Altaïr garde le donjon des Bouftous : « Donner la clé des bouftous » ou « Utiliser le trousseau de clefs ».
        MapPosition firstRoom = new MapPosition(2073, 409);
        assertThat(npcs.findPassages(1856, 660)).containsExactly(
                new DialogPassage(564, DialogPassage.Toll.KEY, OptionalInt.of(1568), List.of(), firstRoom),
                new DialogPassage(6602, DialogPassage.Toll.KEYRING, OptionalInt.of(1568), List.of(), firstRoom));
        assertThat(npcs.findPassages(1856, 677)).isEmpty();
        Dungeon gobballs = dungeons.findAll().stream().filter(found -> found.name().equals("Bouftou"))
                .findFirst().orElseThrow();
        assertThat(gobballs.entranceMapId()).isEqualTo(1856);
        assertThat(gobballs.keyItemId()).hasValue(1568);
        assertThat(gobballs.firstRoom()).isEqualTo(new MapPosition(2073, 409));

        assertThat(dungeons.findRoom(2073).orElseThrow().nextRooms()).containsExactly(new MapPosition(2074, 409));
        assertThat(dungeons.findRoom(ASTRUB_START)).isEmpty();
        JdbcMonsterRepository monsters = new JdbcMonsterRepository(jdbc, transaction);
        assertThat(monsters.findFixedGroups(2073)).hasSize(1);
        assertThat(monsters.findRules(2074).filter(rules -> !rules.spawnsNothing())).as("no random group").isEmpty();
        // Le Wabbit n'avait pas de groupe fixe : il vient de la migration des donjons.
        assertThat(monsters.findFixedGroups(1783)).isNotEmpty();
    }

    @Test
    void everyFightRoomOfADungeonIsADungeonMap() {
        JdbcDungeonRepository dungeons = new JdbcDungeonRepository(jdbc);
        for (Dungeon dungeon : dungeons.findAll()) {
            Set<Integer> seen = new HashSet<>();
            Deque<Integer> ahead = new ArrayDeque<>(List.of(dungeon.firstRoom().mapId()));
            while (!ahead.isEmpty()) {
                int room = ahead.pop();
                if (!seen.add(room)) {
                    continue;
                }
                dungeons.findRoom(room).ifPresent(found -> {
                    assertThat(dungeons.isInDungeon(room)).as("%s, room %d", dungeon.name(), room).isTrue();
                    found.nextRooms().forEach(next -> ahead.add(next.mapId()));
                });
            }
            assertThat(dungeons.isInDungeon(dungeon.firstRoom().mapId())).as(dungeon.name()).isTrue();
        }
        // Belvédère d'Ilyzaelle, Sanctuaires de Qu'Tan et de Pandala, antres de Skeunk et du Koulosse, labyrinthe.
        assertThat(List.of(11976, 11967, 12281, 8966, 8954, 9553)).allMatch(dungeons::isInDungeon);
        // Astrub, l'entrée du donjon des Bouftous, Dark Vlad, une mine.
        assertThat(List.of(ASTRUB_START, 1856, 325, 1687)).noneMatch(dungeons::isInDungeon);
    }

    @Test
    void rareMonstersTakeTheirTimeToComeBack() {
        JdbcMonsterRepository monsters = new JdbcMonsterRepository(jdbc, transaction);

        assertThat(monsters.findFixedGroups(325).getFirst().returnDelay()).as("Dark Vlad")
                .contains(Duration.ofSeconds(21_200));
        assertThat(monsters.findFixedGroups(2038).getFirst().returnDelay()).as("Meulou").contains(Duration.ofHours(22));
        assertThat(monsters.findFixedGroups(2073).getFirst().returnDelay()).as("dungeon room").isEmpty();
    }

    @Test
    void someMonstersAreAggressive() {
        JdbcMonsterRepository monsters = new JdbcMonsterRepository(jdbc, transaction);

        // Chafer 1 case, Wo Wabbit 3 ; un Milicien n'attaque que les ennemis de Bonta.
        assertThat(monsters.findAggressions(ASTRUB_START)).containsEntry(54, new Aggression(1, Alignment.NEUTRAL))
                .containsEntry(97, new Aggression(3, Alignment.NEUTRAL))
                .containsEntry(296, new Aggression(10, Alignment.BONTA))
                .doesNotContainKey(118);
        int mine = jdbc.queryForObject("SELECT MIN(id) FROM maps WHERE sub_area_id = 96", Integer.class);
        assertThat(monsters.findAggressions(mine)).as("dark miners defend their mines").containsKey(118);
    }

    @Test
    void everyDungeonLeadsToWalkableCells() {
        JdbcDungeonRepository dungeons = new JdbcDungeonRepository(jdbc);
        List<MapPosition> arrivals = new ArrayList<>();
        dungeons.findAll().forEach(dungeon -> arrivals.add(dungeon.firstRoom()));
        jdbc.queryForList("SELECT DISTINCT map_id FROM dungeon_rooms", Integer.class)
                .forEach(room -> arrivals.addAll(dungeons.findRoom(room).orElseThrow().nextRooms()));

        assertThat(dungeons.findAll()).hasSizeGreaterThan(25);
        assertThat(arrivals).hasSizeGreaterThan(300).allSatisfy(arrival -> assertThat(
                MapLayout.of(maps.findById(arrival.mapId()).orElseThrow()).isWalkable(arrival.cellId()))
                .as("arrival %s", arrival).isTrue());
    }

    @Test
    void everyMapExitLeadsToAWalkableCell() {
        Map<Integer, MapLayout> layouts = new HashMap<>();
        List<MapPosition> arrivals = jdbc.query("SELECT DISTINCT target_map_id, target_cell_id FROM map_exits",
                (row, rowNumber) -> new MapPosition(row.getInt(1), row.getInt(2)));

        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM map_exits", Integer.class)).isGreaterThan(23_700);
        assertThat(arrivals).filteredOn(arrival -> !layouts.computeIfAbsent(arrival.mapId(),
                map -> MapLayout.of(maps.findById(map).orElseThrow())).isWalkable(arrival.cellId())).isEmpty();
    }

    @Test
    void theJungleOfMoonAsksForKokokoNuts() {
        JdbcTeleporterRepository exits = new JdbcTeleporterRepository(jdbc);

        assertThat(exits.findAt(new MapPosition(1711, 452)).orElseThrow().tolls())
                .containsExactly(new Teleporter.Toll(997, "Noix de Kokoko", 4, true));
        assertThat(exits.findAt(new MapPosition(822, 356)).orElseThrow().tolls()).hasSize(3)
                .noneMatch(Teleporter.Toll::consumed);
    }

    @Test
    void dungeonRoomsHoldTheirOwnMonsters() {
        JdbcMonsterRepository monsters = new JdbcMonsterRepository(jdbc, transaction);

        // Donjon des Champs : ses plantes, et non les champignons du donjon Fungus.
        assertThat(membersOn(monsters, 9768)).containsOnly(59, 61, 79);
        assertThat(membersOn(monsters, 10164)).contains(924, 926, 927, 928).doesNotContain(257, 258, 260);
        assertThat(membersOn(monsters, 8962)).as("Koulosse").isNotEmpty();
        List<Integer> crowded = jdbc.queryForList("SELECT DISTINCT map_id FROM fixed_monster_groups", Integer.class);
        assertThat(crowded).allSatisfy(map -> {
            MapLayout layout = MapLayout.of(maps.findById(map).orElseThrow());
            assertThat(monsters.findFixedGroups(map)).allMatch(group -> layout.isWalkable(group.position().cellId()));
        });
    }

    @Test
    void merchantsKnownToSellSomethingHaveAStall() {
        String stall = "SELECT item_template_id FROM npc_sales WHERE npc_template_id = ? ORDER BY position";
        assertThat(jdbc.queryForList(stall, Integer.class, 166)).containsExactly(1468, 1463, 1460, 1459, 1473);
        assertThat(jdbc.queryForList(stall, Integer.class, 277)).containsExactly(491);
        assertThat(jdbc.queryForList(stall, Integer.class, 409)).containsExactly(6601);
    }

    /** Valeurs déduites de ce que disent ces PNJ et de ce que vendent leurs semblables. */
    @Test
    void tavernKeepersServeDrinksAndAuctioneersGreetTheirCustomers() {
        String stall = "SELECT item_template_id FROM npc_sales WHERE npc_template_id = ? ORDER BY position";
        assertThat(jdbc.queryForList(stall, Integer.class, 711)).containsExactly(311, 7517);
        assertThat(jdbc.queryForList(stall, Integer.class, 295)).containsExactly(2044, 2089, 2351);
        assertThat(jdbc.queryForList(stall, Integer.class, 292)).endsWith(2087);
        assertThat(jdbc.queryForList("SELECT name FROM npc_templates WHERE greeting_question_id IS NULL "
                + "AND (name LIKE 'Vendeur%de Bonta' OR name LIKE 'Vendeur%de Brâkmar')", String.class)).isEmpty();
        assertThat(new JdbcNpcRepository(jdbc).findTemplates(Set.of(692)).get(692).greetingQuestionId())
                .as("banker of Pandala").isEqualTo(318);
    }

    /** Ses familiers, ses boucliers et ses dragodindes se vendent au Duty Free. */
    @Test
    void mercenaryDiscipleLeavesHisGoodsToTheDutyFree() {
        int disciple = 605;
        assertThat(new JdbcItemTemplateRepository(jdbc).findSoldBy(disciple)).isEmpty();
        assertThat(jdbc.queryForList("SELECT map_id FROM npc_placements WHERE template_id = ? ORDER BY map_id",
                Integer.class, disciple)).containsExactly(5222, 7409);
        assertThat(new JdbcNpcRepository(jdbc).findTemplates(Set.of(disciple)).get(disciple).greetingQuestionId())
                .isEqualTo(2449);
        assertThat(new JdbcItemTemplateRepository(jdbc).findSoldBy(2033)).extracting(ItemTemplate::id)
                .containsExactlyElementsOf(IntStream.rangeClosed(7807, 7876).boxed().toList());
        // Un exemple de chaque sorte : Chacha, Dragodinde Rousse, Bouclier du Bouftou.
        assertThat(jdbc.queryForList("""
                SELECT DISTINCT s.item_template_id FROM npc_sales s
                JOIN npc_placements p ON p.template_id = s.npc_template_id
                WHERE p.map_id BETWEEN 10114 AND 10122 AND s.item_template_id IN (1728, 7811, 9025)""",
                Integer.class)).containsExactlyInAnyOrder(1728, 7811, 9025);
    }

    @Test
    void someNpcsBarterTheirGoods() {
        JdbcItemTemplateRepository templates = new JdbcItemTemplateRepository(jdbc);

        assertThat(templates.findBartersOf(59)).containsExactly(new NpcBarter(920, 1, Map.of(919, 1)),
                new NpcBarter(782, 1, Map.of(434, 10, 435, 10)), new NpcBarter(454, 1, Map.of(307, 10)),
                new NpcBarter(783, 1, Map.of(307, 100)), new NpcBarter(501, 1, Map.of(436, 1)));
        assertThat(templates.findBartersOf(913)).as("mount certificates").hasSize(57);
        assertThat(templates.findBartersOf(100)).isEmpty();
    }

    @Test
    void shopsOfTheTroolFairAreStocked() {
        String stall = "SELECT item_template_id FROM npc_sales WHERE npc_template_id = ? ORDER BY position";
        assertThat(jdbc.queryForList(stall, Integer.class, 397)).containsExactly(6670, 6669, 6668);
        assertThat(jdbc.queryForList(stall, Integer.class, 401)).containsExactly(6667, 6666, 992, 991, 990, 989);
        assertThat(jdbc.queryForList(stall, Integer.class, 402)).containsExactly(6648, 6649, 6650, 6651, 6652, 6626);
        assertThat(jdbc.queryForList(stall, Integer.class, 404)).containsExactly(6643, 6644, 6646, 6647);
    }

    @Test
    void npcsAskForWhatTheyAnnounce() {
        JdbcItemTemplateRepository templates = new JdbcItemTemplateRepository(jdbc);

        assertThat(templates.findBartersOf(97)).containsExactly(new NpcBarter(433, 1, Map.of(394, 5)));
        assertThat(templates.findBartersOf(51)).contains(new NpcBarter(492, 1, Map.of(287, 5)));
        assertThat(templates.findBartersOf(129)).containsExactly(new NpcBarter(848, 1, Map.of(847, 10)));
        assertThat(templates.findBartersOf(101)).contains(new NpcBarter(799, 1, Map.of(393, 70)));
        assertThat(templates.findBartersOf(46)).contains(new NpcBarter(499, 1, Map.of(290, 1)));
        assertThat(templates.findBartersOf(23)).containsExactly(new NpcBarter(420, 1, Map.of(285, 1)));
        assertThat(templates.findBartersOf(90)).containsExactly(new NpcBarter(778, 1, Map.of(306, 80)));
    }

    @Test
    void theTrialsOfTheOrdersGiveARank() {
        JdbcQuestRepository quests = new JdbcQuestRepository(jdbc);

        assertThat(quests.findOrderQuests()).hasSize(18)
                .contains(new OrderQuest(433, 2), new OrderQuest(109, 3), new OrderQuest(125, 31));
        assertThat(quests.findQuest(120).orElseThrow().steps().getFirst().objectives())
                .filteredOn(objective -> objective.id() == 2963).singleElement()
                .isEqualTo(new QuestObjective(2963, ObjectiveType.ESCORT, 0, 10077, 0, 1, Set.of(45), 0));
        assertThat(new JdbcNpcRepository(jdbc).findAnswer(4661).orElseThrow().actions())
                .contains(new AnswerAction.LeaveOrder());
    }

    @Test
    void theQuestsOfBothCitiesRaiseTheAlignmentLevel() {
        JdbcQuestRepository quests = new JdbcQuestRepository(jdbc);

        assertThat(quests.findCityQuests()).hasSize(144)
                .contains(new CityQuest(57, Alignment.BONTA, 4), new CityQuest(414, Alignment.BRAKMAR, 41),
                        new CityQuest(333, Alignment.BONTA, 71), new CityQuest(317, Alignment.BRAKMAR, 71));
        assertThat(quests.findQuest(263).orElseThrow().steps().get(2).objectives()).as("poison to steal").containsExactly(
                new QuestObjective(2789, ObjectiveType.DISCOVER_MAP, 0, 0, 0, 10, Set.of(12075), 0, 10007));
        assertThat(quests.findQuest(84).orElseThrow().steps().getFirst().objectives()).singleElement()
                .satisfies(objective -> assertThat(objective.type()).isEqualTo(ObjectiveType.LOSE_FIGHT));
        assertThat(quests.findQuest(80).orElseThrow().stepIdsAfter(705)).as("the poisoner never cooks").isEmpty();
        assertThat(quests.findQuestIdOfStep(705)).contains(80);
        assertThat(quests.findGreetings(180)).filteredOn(greeting -> greeting.questId() == 58)
                .filteredOn(greeting -> greeting.when() == QuestGreeting.When.AVAILABLE).singleElement()
                .satisfies(greeting -> assertThat(greeting.audience().conditions())
                        .isEqualTo(ItemConditions.parse("Ps=1")));
    }

    @Test
    void everyHarvestedResourceHasAProtectorWithFiveGrades() {
        JdbcJobCatalog jobs = new JdbcJobCatalog(jdbc);
        JdbcMonsterRepository monsters = new JdbcMonsterRepository(jdbc, transaction);

        Set<Integer> resources = jobs.jobs().stream().flatMap(job -> jobs.skillsOf(job.id()).stream())
                .flatMap(skill -> jobs.resourcesOf(skill.skillId()).stream())
                .collect(Collectors.toSet());
        assertThat(resources).filteredOn(resource -> jobs.protectorOf(resource).isEmpty())
                .as("the fish of the competition").containsExactly(2187);
        Set<Integer> protectors = resources.stream().flatMapToInt(resource -> jobs.protectorOf(resource).stream())
                .boxed().collect(Collectors.toSet());
        assertThat(protectors).hasSize(57);
        assertThat(monsters.findMonsters(protectors).values())
                .allSatisfy(protector -> assertThat(protector.levels()).containsExactly(10, 20, 30, 40, 50));
        assertThat(monsters.findUncapturable(protectors)).isEqualTo(protectors);
    }

    @Test
    void everyDoorOfTheMovingMazeHidesTheOnlyWayOutOnItsSide() {
        List<MazeDoor> doors = new JdbcMazeRepository(jdbc).findDoors();

        assertThat(doors).hasSize(100).extracting(MazeDoor::mapId).containsOnly(
                IntStream.rangeClosed(9371, 9395).boxed().toArray(Integer[]::new));
        assertThat(doors).filteredOn(door -> door.targetMapId() == 9395).as("doors to the heart").hasSize(4);
        assertThat(doors).allSatisfy(door -> {
            MapLayout layout = MapLayout.of(maps.findById(door.mapId()).orElseThrow());
            assertThat(layout.areNeighbours(door.cellId(), door.exitCellId())).as("exit of %s", door).isTrue();
            assertThat(layout.isWalkable(2 * door.cellId() - door.exitCellId())).as("step before %s", door).isTrue();
        });
    }

    @Test
    void theKitchensOfTheMilitiasAreOpenToAll() {
        JdbcJobCatalog jobs = new JdbcJobCatalog(jdbc);

        assertThat(jobs.isOpenToAll(22)).isTrue();
        assertThat(jobs.isOpenToAll(101)).as("the saw of the lumberjacks").isFalse();
        assertThat(jobs.recipe(22, Map.of(537, 1))).isPresent();
    }

    @Test
    void incarnamGroupsStaySmallAndItsScarecrowStandsAlone() {
        JdbcMonsterRepository monsters = new JdbcMonsterRepository(jdbc, transaction);
        String incarnamMaps = "SELECT m.id FROM maps m JOIN sub_areas s ON s.id = m.sub_area_id WHERE s.area_id = 45";

        assertThat(jdbc.queryForObject("SELECT MAX(max_group_size) FROM map_monster_spawns WHERE map_id IN ("
                + incarnamMaps + ")", Integer.class)).isEqualTo(4);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM map_monster_candidates WHERE monster_id = 999",
                Integer.class)).isZero();
        List<Integer> scarecrowMaps = jdbc.queryForList("""
                SELECT g.map_id FROM fixed_monster_groups g
                JOIN fixed_monster_group_members m ON m.group_id = g.id WHERE m.monster_id = 999""", Integer.class);
        assertThat(scarecrowMaps).hasSize(10).allSatisfy(map -> {
            assertThat(membersOn(monsters, map)).containsExactly(999);
            assertThat(monsters.findRules(map)).isEmpty();
            assertThat(monsters.findFixedGroups(map).getFirst().motionless()).isTrue();
            int cell = monsters.findFixedGroups(map).getFirst().position().cellId();
            assertThat(MapLayout.of(maps.findById(map).orElseThrow()).holdsMonsters(cell)).isTrue();
            assertThat(jdbc.queryForList("SELECT cell_id FROM npc_placements WHERE map_id = ?", Integer.class, map))
                    .doesNotContain(cell);
        });
        assertThat(monsters.findFixedGroups(10363)).as("Incarnam dungeon untouched").singleElement()
                .satisfies(group -> {
                    assertThat(group.motionless()).isFalse();
                    assertThat(group.members()).hasSize(8);
                });
    }

    /** Compositions du Retro : 5, 6, 7 puis 8 monstres, et rien qui dépasse le niveau de l'île. */
    @Test
    void incarnamDungeonRoomsHoldTheirWholeGroup() {
        JdbcMonsterRepository monsters = new JdbcMonsterRepository(jdbc, transaction);

        assertThat(membersOn(monsters, 10360)).containsExactlyInAnyOrder(970, 974, 975, 978, 982);
        assertThat(membersOn(monsters, 10361)).hasSize(6);
        assertThat(membersOn(monsters, 10362)).containsExactlyInAnyOrder(972, 973, 976, 977, 983, 984, 996);
        assertThat(membersOn(monsters, 10363)).containsExactlyInAnyOrder(971, 976, 978, 980, 981, 983, 996, 1001);
    }

    /** Salles qui avaient perdu des monstres : leur nombre est celui des guides du Retro. */
    @Test
    void dungeonRoomsHoldTheirWholeGroup() {
        JdbcMonsterRepository monsters = new JdbcMonsterRepository(jdbc, transaction);
        Map<Integer, Integer> sizes = Map.ofEntries(Map.entry(8716, 4), Map.entry(8718, 4), Map.entry(8721, 5),
                Map.entry(8723, 8), Map.entry(8711, 8), Map.entry(11879, 5), Map.entry(11887, 8),
                Map.entry(11888, 8), Map.entry(11889, 8), Map.entry(11890, 8), Map.entry(2083, 8),
                Map.entry(7522, 8), Map.entry(9774, 7), Map.entry(10156, 8), Map.entry(10160, 6),
                Map.entry(10161, 8), Map.entry(10163, 8), Map.entry(10164, 8), Map.entry(2096, 8),
                Map.entry(11941, 8), Map.entry(8203, 8), Map.entry(8326, 7), Map.entry(10176, 5),
                Map.entry(10194, 8), Map.entry(9784, 8), Map.entry(9528, 3), Map.entry(8714, 8),
                Map.entry(9121, 8), Map.entry(9122, 8), Map.entry(11079, 8), Map.entry(11128, 7),
                Map.entry(11133, 8), Map.entry(2113, 8), Map.entry(2114, 8), Map.entry(2118, 6));

        sizes.forEach((map, size) -> assertThat(membersOn(monsters, map)).as("room %d", map).hasSize(size));
        assertThat(membersOn(monsters, 2083)).containsExactlyInAnyOrder(147, 148, 148, 148, 101, 101, 101, 101);
        assertThat(membersOn(monsters, 10164)).as("one single boss").containsOnlyOnce(928);
        assertThat(monsters.findRules(11084).filter(rules -> !rules.spawnsNothing())).as("no random group").isEmpty();
    }

    @Test
    void noDungeonGroupIsLargerThanAFight() {
        assertThat(jdbc.queryForList("""
                SELECT g.map_id FROM fixed_monster_groups g
                JOIN fixed_monster_group_members m ON m.group_id = g.id
                WHERE g.map_id IN (SELECT map_id FROM dungeon_maps)
                GROUP BY g.id, g.map_id HAVING COUNT(*) > 8""", Integer.class)).isEmpty();
    }

    private static List<Integer> membersOn(JdbcMonsterRepository monsters, int mapId) {
        return monsters.findFixedGroups(mapId).stream().flatMap(group -> group.members().stream())
                .map(FixedMonsterGroup.Member::monsterId).toList();
    }

    @Test
    void mostMonstersMetInTheWorldLeaveSomething() {
        // Restent sans butin : fantômes, gardes, cibles d'entraînement, protecteurs, les sept cœurs de village,
        // la suite d'Ilyzaelle, Chafer Lamicel, Dardondakal, le Coffre au trésor des Forgerons…
        assertThat(jdbc.queryForObject("""
                SELECT COUNT(*) FROM monsters
                WHERE id NOT IN (SELECT monster_id FROM monster_drops WHERE availability = 'PERMANENT')
                AND (id IN (SELECT monster_id FROM map_monster_candidates)
                     OR id IN (SELECT monster_id FROM fixed_monster_group_members))""", Integer.class)).isEqualTo(78);
        // Larve Bleue : sa peau pour tous, sa chair pour les chasseurs.
        assertThat(new JdbcCombatDataRepository(jdbc).findMonsterLoot(31).drops())
                .contains(new MonsterLoot.Drop(362, 30, 100, 1),
                        new MonsterLoot.Drop(1898, 60, 0, 1, new DropCondition.HunterLevel(1), Set.of()));
        // Les Zoths du village laissent la même chose que ceux de la savane.
        String zoth = "SELECT item_template_id FROM monster_drops WHERE monster_id = ? ORDER BY item_template_id";
        assertThat(jdbc.queryForList(zoth, Integer.class, 1106)).isNotEmpty()
                .isEqualTo(jdbc.queryForList(zoth, Integer.class, 1056));
    }

    @Test
    void theKnightIsReadyToFightAtEveryLevel() {
        assertThat(new JdbcCombatDataRepository(jdbc).findMonsterGrades(394))
                .extracting(MonsterGradeStats::level, MonsterGradeStats::life, MonsterGradeStats::actionPoints,
                        grade -> grade.spells().size())
                .containsExactly(tuple(50, 300, 5, 4), tuple(80, 675, 6, 4), tuple(110, 1050, 7, 4),
                        tuple(140, 1425, 8, 4), tuple(170, 1800, 9, 4), tuple(200, 2175, 10, 4));
    }

    @Test
    void questItemsFallOnlyWhereAndWhenTheyAreNeeded() {
        JdbcCombatDataRepository combat = new JdbcCombatDataRepository(jdbc);
        // La cuisse que demande Unterix, dans le combat qu'il lance.
        assertThat(combat.findMonsterLoot(101).drops())
                .contains(new MonsterLoot.Drop(2041, 100, 100, 1, new DropCondition.CarriedItem(2039), Set.of(7388)));
        // Masque de Kanniboul : un seul à la fois. Padgref Demoël : pendant sa quête.
        assertThat(combat.findMonsterLoot(211).drops())
                .contains(new MonsterLoot.Drop(1016, 50, 0, 1, new DropCondition.FirstCopy(), Set.of()));
        assertThat(combat.findMonsterLoot(459).drops())
                .contains(new MonsterLoot.Drop(6870, 100, 0, 1, new DropCondition.OngoingQuest(29), Set.of()));
        // Flaques de gelée : seulement dans la dimension des gelées.
        MonsterLoot.Drop puddle = combat.findMonsterLoot(55).drops().stream()
                .filter(drop -> drop.itemTemplateId() == 2430).findFirst().orElseThrow();
        assertThat(puddle.fallsOn(6817)).isTrue();
        assertThat(puddle.fallsOn(1371)).isFalse();
        // Le chasseur : la marque, le combat, puis le métier.
        JdbcNpcRepository npcs = new JdbcNpcRepository(jdbc);
        assertThat(npcs.findAnswer(1966).orElseThrow().actions()).contains(new AnswerAction.StartFight(101, 4));
        assertThat(npcs.findAnswer(1968).orElseThrow().actions()).first().isEqualTo(new AnswerAction.LearnJob(41));
    }

    @Test
    void questMonstersCanFight() {
        JdbcCombatDataRepository combat = new JdbcCombatDataRepository(jdbc);
        MonsterGradeStats krachan = combat.findMonsterGrades(399).getLast();
        assertThat(krachan.life()).isEqualTo(7550);
        assertThat(krachan.actionPoints()).isEqualTo(6);
        assertThat(krachan.movementPoints()).isEqualTo(3);
        assertThat(krachan.spells()).extracting(MonsterGradeStats.MonsterSpell::spellId).containsExactly(208, 205, 224);
        // Dike Tarak et Puja Mustam : aucune source ne dit ce qu'ils valent.
        assertThat(jdbc.queryForList("""
                SELECT DISTINCT monster_id FROM monster_grades
                WHERE action_points = 1 AND movement_points = 1 AND life = 10
                  AND monster_id IN (370, 376, 398, 399, 400, 402, 405, 458, 469, 470, 482, 505, 506, 567, 776, 951,
                                     953, 993, 1002, 1233, 2670)
                ORDER BY monster_id""", Integer.class)).containsExactly(398, 405);
        assertThat(combat.findMonsterLoot(1072).drops()).extracting(MonsterLoot.Drop::itemTemplateId)
                .contains(8770, 8777, 8916, 8997);
    }

    @Test
    void everyDungeonAsksForItsKeyAndTheKeyringHoldsOneForEachKeyringPassage() {
        JdbcDungeonRepository dungeons = new JdbcDungeonRepository(jdbc);
        for (Dungeon dungeon : dungeons.findAll()) {
            int key = dungeon.keyItemId().orElseThrow();
            assertThat(jdbc.queryForObject("""
                    SELECT COUNT(*) FROM dialog_passages p JOIN npc_placements n ON n.map_id = p.map_id
                    WHERE p.map_id = ? AND p.key_item_id = ? AND p.target_map_id = ?""", Integer.class,
                    dungeon.entranceMapId(), key, dungeon.firstRoom().mapId())).as("gate of %s", dungeon.name())
                    .isPositive();
            assertThat(jdbc.queryForObject("""
                    SELECT COUNT(*) FROM map_exits WHERE map_id = ? AND target_map_id = ?""", Integer.class,
                    dungeon.entranceMapId(), dungeon.firstRoom().mapId())).as("open door of %s", dungeon.name())
                    .isZero();
        }
        assertThat(jdbc.queryForList("""
                SELECT DISTINCT key_item_id FROM dialog_passages
                WHERE toll NOT IN ('FREE', 'KEY') AND key_item_id NOT IN (
                    SELECT min_value FROM item_template_effects WHERE template_id = 10207 AND effect_id = 814)""",
                Integer.class)).isEmpty();
    }

    @Test
    void theLastRoomOfEveryDungeonHasAWayOut() {
        assertThat(jdbc.queryForList("""
                SELECT DISTINCT r.target_map_id FROM dungeon_rooms r
                WHERE r.target_map_id NOT IN (SELECT map_id FROM dungeon_rooms)
                  AND r.target_map_id NOT IN (SELECT map_id FROM map_exits)
                  AND r.target_map_id NOT IN (SELECT map_id FROM dialog_passages)
                  AND r.target_map_id NOT IN (SELECT map_id FROM relic_candles)
                  AND r.target_map_id NOT IN (
                      SELECT p.map_id FROM npc_placements p JOIN npc_templates t ON t.id = p.template_id
                      JOIN dialog_question_answers q ON q.question_id = t.greeting_question_id
                      JOIN dialog_answer_effects e ON e.answer_id = q.answer_id AND e.effect = 'TELEPORT')
                ORDER BY 1""", Integer.class)).isEmpty();
    }

    @Test
    void passagesLeadToWalkableCells() {
        List<MapPosition> arrivals = jdbc.query("SELECT DISTINCT target_map_id, target_cell_id FROM dialog_passages",
                (row, rowNumber) -> new MapPosition(row.getInt(1), row.getInt(2)));

        assertThat(arrivals).hasSizeGreaterThan(60).allSatisfy(arrival -> assertThat(
                MapLayout.of(maps.findById(arrival.mapId()).orElseThrow()).isWalkable(arrival.cellId()))
                .as("arrival %s", arrival).isTrue());
    }

    @Test
    void gatekeepersSpeakDifferentlyOnEachMap() {
        JdbcNpcRepository npcs = new JdbcNpcRepository(jdbc);

        // Lorkos garde aussi l'entrée du Minotot, une fois le Minotoror vaincu.
        assertThat(npcs.findGreetingOn(9877, 783)).hasValue(3210);
        assertThat(npcs.findGreetingOn(9538, 783)).isEmpty();
        assertThat(npcs.findAnswer(2528).orElseThrow().actions()).contains(new AnswerAction.LearnSpell(413));
        // Les broches des quatre soeurs sont montrées à Frivolak, puis données à Skeunk.
        assertThat(npcs.findPassages(8973, 3139).getFirst().items()).hasSize(4)
                .noneMatch(DialogPassage.RequiredItem::consumed);
        assertThat(npcs.findPassages(8978, 3144).getFirst().items()).hasSize(4)
                .allMatch(DialogPassage.RequiredItem::consumed);
    }

    @Test
    void readsMonstersInLevelsAlthoughTablesStoreGrades() {
        JdbcMonsterRepository monsters = new JdbcMonsterRepository(jdbc, transaction);

        assertThat(monsters.findMonsters(Set.of(31)).get(31).name()).isEqualTo("Larve Bleue");
        MapMonsterRules rules = monsters.findRules(5).orElseThrow();
        assertThat(rules.pool()).hasSize(10);
        for (MonsterGrade grade : rules.pool()) {
            assertThat(monsters.findMonsters(Set.of(grade.monsterId())).get(grade.monsterId()).hasLevel(grade.level()))
                    .isTrue();
        }
        List<FixedMonsterGroup> fixed = monsters.findFixedGroups(534);
        assertThat(fixed).extracting(FixedMonsterGroup::position).contains(new MapPosition(534, 211));
    }

    /** Chaque archimonstre a au moins un congénère sur une carte où il a le droit d'apparaître. */
    @Test
    void everyArchmonsterCanReplaceOneOfItsKindOutsideDungeons() {
        assertThat(jdbc.queryForObject("""
                SELECT COUNT(DISTINCT a.archmonster_id) FROM archmonster_bases a
                JOIN map_monster_candidates c ON c.monster_id = a.base_monster_id
                JOIN map_monster_spawns s ON s.map_id = c.map_id AND s.group_count > 0
                WHERE c.map_id NOT IN (SELECT map_id FROM archmonster_barred_maps)""", Integer.class)).isEqualTo(286);
        assertThat(jdbc.queryForObject("""
                SELECT COUNT(*) FROM map_monster_candidates
                WHERE monster_id IN (SELECT archmonster_id FROM archmonster_bases)""", Integer.class))
                .as("never an ordinary monster").isZero();
        assertThat(jdbc.queryForObject("""
                SELECT COUNT(*) FROM archmonster_bases a WHERE
                (SELECT GROUP_CONCAT(level) FROM monster_grades WHERE monster_id = a.archmonster_id) <>
                (SELECT GROUP_CONCAT(level) FROM monster_grades WHERE monster_id = a.base_monster_id)""",
                Integer.class)).as("same levels as its kind").isZero();

        JdbcMonsterRepository monsters = new JdbcMonsterRepository(jdbc, transaction);
        int field = jdbc.queryForObject("""
                SELECT MIN(map_id) FROM map_monster_candidates WHERE monster_id = 31
                AND map_id NOT IN (SELECT map_id FROM archmonster_barred_maps)""", Integer.class);
        assertThat(monsters.findArchmonsters(field).byBase().get(31)).extracting(MonsterTemplate::name)
                .containsExactly("Larvonika l'Instrument");
        int dungeon = jdbc.queryForObject("""
                SELECT MIN(c.map_id) FROM map_monster_candidates c
                JOIN archmonster_barred_maps b ON b.map_id = c.map_id
                JOIN archmonster_bases a ON a.base_monster_id = c.monster_id""", Integer.class);
        assertThat(monsters.findArchmonsters(dungeon)).isEqualTo(ArchmonsterZone.NONE);
    }

    @Test
    void gameMastersEditNpcsAndMonsterRulesOfAMap() {
        int mapId = jdbc.queryForObject(
                "SELECT MIN(id) FROM maps WHERE id NOT IN (SELECT map_id FROM map_monster_spawns)", Integer.class);
        JdbcNpcRepository npcs = new JdbcNpcRepository(jdbc);
        NpcSpawn spawn = new NpcSpawn(192, new MapPosition(mapId, 1), Orientation.SOUTH_WEST);

        npcs.placeNpc(spawn);
        assertThat(npcs.findSpawnsOn(mapId)).contains(spawn);
        assertThat(npcs.removeNpc(spawn.position())).isTrue();
        assertThat(npcs.removeNpc(spawn.position())).isFalse();
        assertThat(npcs.findSpawnsOn(mapId)).doesNotContain(spawn);

        JdbcMonsterRepository monsters = new JdbcMonsterRepository(jdbc, transaction);
        int larva = monsters.findMonsters(Set.of(31)).get(31).levels().getFirst();
        MapMonsterRules rules = new MapMonsterRules(mapId, List.of(new MonsterGrade(31, larva),
                new MonsterGrade(31, larva)), 2, 5);
        monsters.replaceRules(rules);
        assertThat(monsters.findRules(mapId)).contains(rules);
        monsters.replaceRules(rules.withSettings(4, 1).withPool(List.of()));
        assertThat(monsters.findRules(mapId)).contains(new MapMonsterRules(mapId, List.of(), 4, 1));
        assertThatThrownBy(() -> monsters.replaceRules(rules.withPool(List.of(new MonsterGrade(31, 999)))))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(monsters.findRules(mapId)).as("a refused pool changes nothing")
                .contains(new MapMonsterRules(mapId, List.of(), 4, 1));
        assertThat(jdbc.queryForList("PRAGMA foreign_key_check")).isEmpty();
    }

    @Test
    void readsTheExperienceTable() {
        Map<Integer, Long> floors = new JdbcExperienceRepository(jdbc).load().floorsByLevel();

        assertThat(floors).hasSizeGreaterThanOrEqualTo(200).containsEntry(1, 0L);
        assertThat(new JdbcExperienceRepository(jdbc).load().ceilingOf(new Level(1))).isPositive();
    }

    @Test
    void readsWeaponStatsFromTheClient() {
        JdbcCombatDataRepository combat = new JdbcCombatDataRepository(jdbc);

        // Epée de Boisaille : 4 PA, au contact, 1/50 de coup critique (+5), 1/30 d'échec critique
        assertThat(combat.findWeapon(42)).contains(new WeaponStats(4, 1, 1, 50, 30, 5, false, false));
        assertThat(combat.findWeapon(39)).as("an amulet is no weapon").isEmpty();
        assertThat(combat.findSpell(0).orElseThrow().name()).isEqualTo("Coup de poing");
    }

    @Test
    void everySpellEffectOfTheClientIsKnownByTheFight() {
        List<Integer> unknown = jdbc.queryForList("SELECT DISTINCT effect_id FROM spell_effects ORDER BY effect_id",
                Integer.class).stream().filter(effectId -> EffectKind.of(effectId).isEmpty()).toList();

        assertThat(unknown).as("spell effects silently ignored in fights").isEmpty();
    }

    @Test
    void readsSpellLevelsWithTheirEffects() {
        JdbcCombatDataRepository combat = new JdbcCombatDataRepository(jdbc);
        Spell pressure = combat.findSpell(141).orElseThrow();
        assertThat(pressure.name()).isEqualTo("Pression");
        assertThat(pressure.animation()).isEqualTo(new SpellAnimation(806, "21,2,1"));
        assertThat(pressure.maxLevel()).isEqualTo(6);
        SpellLevel first = pressure.level(1).orElseThrow();
        assertThat(first.actionPoints()).isEqualTo(5);
        assertThat(first.range()).isEqualTo(new SpellLevel.CastRange(1, 2, false, false, true, false));
        assertThat(first.criticalHitRate()).isEqualTo(40);
        assertThat(first.effects()).singleElement()
                .isEqualTo(new SpellEffect(97, 5, 9, 0, 0, 0, "1d5+4", AreaOfEffect.SINGLE_CELL));
        assertThat(first.criticalEffects()).singleElement().extracting(SpellEffect::min).isEqualTo(7);
        assertThat(pressure.level(6).orElseThrow().requiredLevel()).isEqualTo(101);
        assertThat(first.effects().getFirst().targets()).isEqualTo(EffectTargets.ANYONE);

        // Guide de Bravoure ne donne ses dommages qu'au camp du lanceur.
        SpellLevel bravery = combat.findSpell(147).orElseThrow().level(1).orElseThrow();
        assertThat(bravery.effects()).extracting(SpellEffect::targets)
                .containsOnly(new EffectTargets(EffectTargets.NOT_ENEMIES));
        assertThat(bravery.criticalEffects()).extracting(SpellEffect::targets)
                .containsOnly(new EffectTargets(EffectTargets.NOT_ENEMIES));

        // Les sorts de monstres sont là aussi, sans niveau requis.
        Spell bite = combat.findSpell(2000).orElseThrow();
        assertThat(bite.level(1).orElseThrow().requiredLevel()).isZero();
        assertThat(combat.findSpell(-5)).isEmpty();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM spells", Integer.class)).isGreaterThan(2000);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM spell_effects WHERE zone_shape = 'C'", Integer.class))
                .isPositive();
    }

    @Test
    void supportSpellsKeepTheirBonusesToTheSideOfTheCaster() {
        assertThat(targetsOf(111, 89, 126, 2076, 2092)).as("action points").containsOnly(EffectTargets.NOT_ENEMIES);
        assertThat(targetsOf(138, 3020, 101087)).as("damage").containsOnly(EffectTargets.NOT_ENEMIES);
        assertThat(targetsOf(112, 1713)).as("Tuménerv").containsOnly(EffectTargets.NOT_ENEMIES);
        assertThat(targetsOf(105, 1593)).as("Brigandine").containsOnly(EffectTargets.NOT_ENEMIES);
        assertThat(targetsOf(265, 1135)).as("Protection démoniaque").containsOnly(EffectTargets.NOT_ENEMIES);
        assertThat(targetsOf(128, 521, 101037)).as("movement points").containsOnly(EffectTargets.NOT_ENEMIES);
        assertThat(targetsOf(120, 83, 2073, 2074, 2075, 2077, 2078, 2079, 2080, 2081, 2082))
                .as("the action point given back").containsOnly(EffectTargets.ONLY_CASTER);
        assertThat(targetsOf(112, 447, 2154)).as("Furie").containsOnly(EffectTargets.ONLY_CASTER);
        assertThat(targetsOf(111, 115, 1727)).as("open to everyone, says the client").containsOnly(0);
    }

    private List<Integer> targetsOf(int effectId, Integer... spellIds) {
        return Stream.of(spellIds).flatMap(spellId -> {
            List<Integer> targets = jdbc.queryForList(
                    "SELECT targets FROM spell_effects WHERE effect_id = ? AND spell_id = ?", Integer.class, effectId,
                    spellId);
            assertThat(targets).as("effect " + effectId + " of spell " + spellId).isNotEmpty();
            return targets.stream();
        }).toList();
    }

    @Test
    void readsMonsterGradesForCombat() {
        List<MonsterGradeStats> bouftou = new JdbcCombatDataRepository(jdbc).findMonsterGrades(36);
        assertThat(bouftou).hasSize(6);
        MonsterGradeStats first = bouftou.getFirst();
        assertThat(first.level()).isEqualTo(1);
        assertThat(first.life()).isEqualTo(30);
        assertThat(first.actionPoints()).isEqualTo(5);
        assertThat(first.movementPoints()).isEqualTo(2);
        assertThat(first.resistances()).isEqualTo(new Resistances(25, 0, -12, 6, -50, 15, 15));
        assertThat(first.spells()).extracting(MonsterGradeStats.MonsterSpell::spellId).contains(2000);
        assertThat(new JdbcCombatDataRepository(jdbc).findMonsterGrades(-1)).isEmpty();
        MonsterLoot larva = new JdbcCombatDataRepository(jdbc).findMonsterLoot(31);
        assertThat(larva.minKamas()).isEqualTo(50);
        assertThat(larva.maxKamas()).isEqualTo(70);
        assertThat(new JdbcCombatDataRepository(jdbc).findMonsterLoot(-1)).isEqualTo(MonsterLoot.none(-1));
        MonsterLoot tofu = new JdbcCombatDataRepository(jdbc).findMonsterLoot(98);
        assertThat(tofu.drops()).contains(new MonsterLoot.Drop(366, 30, 100, 1));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM monster_drops", Integer.class)).isGreaterThan(2000);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM monster_grades WHERE life <= 1", Integer.class))
                .isLessThan(20);
    }

    @Test
    void readsTheProgressionOfEachBreed() {
        JdbcBreedRepository breeds = new JdbcBreedRepository(jdbc);
        for (Breed breed : Breed.values()) {
            BreedProgression progression = breeds.progressionOf(breed);
            assertThat(progression.spells()).as(breed.name()).hasSize(21);
            assertThat(progression.spells().subList(0, 3)).allMatch(spell -> spell.learnedAt() == 1);
            assertThat(progression.spells()).allMatch(spell -> spell.maxLevel() == 6);
        }
        BreedProgression iop = breeds.progressionOf(Breed.IOP);
        assertThat(iop.spell(141)).hasValueSatisfying(spell -> {
            assertThat(spell.name()).isEqualTo("Pression");
            assertThat(spell.requiredLevel(6)).isEqualTo(101);
        });
        assertThat(iop.costs().tierFor(Characteristic.STRENGTH, 99)).isEqualTo(new BoostCosts.Tier(0, 1, 1));
        assertThat(iop.costs().tierFor(Characteristic.STRENGTH, 100)).isEqualTo(new BoostCosts.Tier(100, 2, 1));
        assertThat(iop.costs().tierFor(Characteristic.WISDOM, 0)).isEqualTo(new BoostCosts.Tier(0, 3, 1));
        assertThat(breeds.progressionOf(Breed.SACRIER).costs().tierFor(Characteristic.VITALITY, 50))
                .isEqualTo(new BoostCosts.Tier(0, 1, 2));
    }

    @Test
    void readsItemConditionsFromTheClient() {
        List<String> expressions = jdbc.queryForList("SELECT expression FROM item_template_conditions", String.class);
        assertThat(expressions).hasSizeGreaterThan(4000).allSatisfy(expression ->
                assertThat(ItemConditions.parse(expression).isEmpty()).as(expression).isFalse());

        JdbcItemTemplateRepository templates = new JdbcItemTemplateRepository(jdbc);
        assertThat(templates.findById(7156).orElseThrow().conditions().expression())
                .isEqualTo("CI>150&CV>150&(PG=2|PG=5)");
        assertThat(templates.findById(2411).orElseThrow().conditions()).isEqualTo(ItemConditions.NONE);
    }

    @Test
    void readsItemEffectsWithVitalityRatherThanLife() {
        JdbcItemTemplateRepository templates = new JdbcItemTemplateRepository(jdbc);
        assertThat(templates.findById(6031).orElseThrow().effects()).containsExactly(
                new ItemEffect(812, 10, 10), new ItemEffect(97, 7, 10), new ItemEffect(157, 5, 5),
                new ItemEffect(125, 10, 10), new ItemEffect(119, 5, 5));
        assertThat(templates.findById(3117).orElseThrow().effects()).contains(new ItemEffect(119, 110, 110));
        assertThat(jdbc.queryForObject("""
                SELECT COUNT(*) FROM item_template_effects e
                JOIN item_templates t ON t.id = e.template_id
                JOIN item_types ty ON ty.id = t.type_id
                WHERE e.effect_id = 110 AND ty.super_type_id IN (1, 2, 3, 4, 5, 7, 10, 11, 13)""", Integer.class))
                .isZero();
    }

    @Test
    void readsItemSetsWithTheirBonuses() {
        JdbcItemTemplateRepository templates = new JdbcItemTemplateRepository(jdbc);
        ItemSet bouftou = templates.findById(2411).orElseThrow().itemSet().orElseThrow();
        assertThat(bouftou.id()).isEqualTo(1);
        assertThat(bouftou.name()).isEqualTo("Panoplie du Bouftou");
        assertThat(bouftou.templateIds()).containsExactlyInAnyOrder(2411, 2414, 2416, 2419, 2422, 2425, 2428);
        assertThat(bouftou.bonusFor(2)).containsExactly(ItemEffect.fixed(118, 5), ItemEffect.fixed(126, 5));
        assertThat(bouftou.bonusFor(7)).contains(ItemEffect.fixed(111, 1));
        assertThat(templates.findSet(1)).contains(bouftou);
        assertThat(templates.findSet(999_999)).isEmpty();
        assertThat(templates.findById(6031).orElseThrow().itemSet()).isEmpty();
    }

    @Test
    void readsCosmeticItemsImportedFromRetro() {
        JdbcItemTemplateRepository templates = new JdbcItemTemplateRepository(jdbc);
        assertThat(templates.findById(10958)).hasValueSatisfying(hat -> {
            assertThat(hat.name()).isEqualTo("Casque du Corbeau Noir");
            assertThat(hat.superType()).isEqualTo(ItemSuperType.HAT);
            assertThat(hat.effects()).isEmpty();
        });
        assertThat(templates.findById(7196).orElseThrow().superType()).isEqualTo(ItemSuperType.SHIELD);
        assertThat(templates.findById(88).orElseThrow().twoHanded()).as("a bow").isTrue();
        assertThat(templates.findById(7196).orElseThrow().twoHanded()).isFalse();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM item_templates WHERE id IN (7196, 9924, 10957, 11472)",
                Integer.class)).isEqualTo(4);
        assertThat(templates.isCosmetic(10958)).isTrue();
        // La Kaskwette est un apparat sur Retro, un chapeau ordinaire en 1.29.1.
        assertThat(templates.isCosmetic(9653)).isFalse();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM item_cosmetics", Integer.class)).isEqualTo(616);
    }

    @Test
    void dutyFreeZoneLinksItsNineMapsAndSellsEveryWearableItem() {
        JdbcTeleporterRepository exits = new JdbcTeleporterRepository(jdbc);
        for (int map = 10114; map <= 10122; map++) {
            assertThat(exits.findOnMap(map)).as("sorties de la carte %d", map).isNotEmpty();
            assertThat(maps.findPlace(map).orElseThrow()).satisfies(place -> {
                assertThat(place.subArea()).isEqualTo("Zone Duty Free");
                assertThat(place.area()).isEqualTo("Duty Free");
                assertThat(place.superArea()).isEqualTo("Duty Free");
            });
        }
        assertThat(exits.findOnMap(10114)).hasSize(4);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM waypoints WHERE map_id = 10114", Integer.class))
                .isEqualTo(1);

        Integer unsold = jdbc.queryForObject("""
                SELECT COUNT(*) FROM item_templates i JOIN item_types t ON t.id = i.type_id
                WHERE t.super_type_id IN (1, 2, 3, 4, 5, 7, 8, 10, 11, 12, 13)
                  AND NOT (i.id BETWEEN 2711 AND 2802 OR i.id BETWEEN 2898 AND 2997 OR i.id BETWEEN 3103 AND 3202
                       OR i.id BETWEEN 3210 AND 3355 OR i.id BETWEEN 3359 AND 3646 OR i.id BETWEEN 3653 AND 4240
                       OR i.id BETWEEN 4243 AND 4380 OR i.id BETWEEN 4383 AND 4683 OR i.id BETWEEN 4685 AND 5121
                       OR i.id BETWEEN 5123 AND 5998 OR i.id BETWEEN 6000 AND 6437)
                  AND i.id NOT BETWEEN 13081 AND 13093 -- fragments de Dofus : Jack Kitshan les remet
                  AND i.id NOT IN (SELECT s.item_template_id FROM npc_sales s
                                   JOIN npc_placements p ON p.template_id = s.npc_template_id
                                   WHERE p.map_id BETWEEN 10114 AND 10122)""", Integer.class);
        assertThat(unsold).isZero();

        JdbcItemTemplateRepository templates = new JdbcItemTemplateRepository(jdbc);
        assertThat(templates.findSoldBy(2012)).extracting(ItemTemplate::superType)
                .contains(ItemSuperType.LIVING_ITEM, ItemSuperType.PET);
        // Vendeurs d'apparat : seulement les apparats Retro ; les objets 1.29 sans effet sont sur les étals ordinaires.
        assertThat(templates.findSoldBy(2013)).extracting(ItemTemplate::id).contains(10958).doesNotContain(8334);
        assertThat(templates.findSoldBy(2026)).extracting(ItemTemplate::id).contains(8334);
        assertThat(templates.findSoldBy(2009)).extracting(ItemTemplate::id).contains(10073);
        for (int seller : new int[] {2013, 2014, 2015, 2016, 2017}) {
            assertThat(templates.findSoldBy(seller)).as("vendeur d'apparat %d", seller).isNotEmpty()
                    .allSatisfy(item -> assertThat(templates.isCosmetic(item.id())).as(item.name()).isTrue());
        }
        assertThat(templates.findSoldBy(2014)).isNotEmpty();
        assertThat(templates.findSoldBy(2004)).extracting(ItemTemplate::id).doesNotContain(4691);
        assertThat(jdbc.queryForObject("""
                SELECT MAX(n) FROM (SELECT COUNT(*) AS n FROM npc_sales s
                                    JOIN npc_placements p ON p.template_id = s.npc_template_id
                                    WHERE p.map_id BETWEEN 10114 AND 10122 GROUP BY s.npc_template_id) stalls""",
                Integer.class)).isLessThanOrEqualTo(150);
        assertThat(templates.findSoldBy(2029)).extracting(ItemTemplate::superType).containsOnly(ItemSuperType.CAPE);
    }

    @Test
    void readsWhatMapsForbidFromTheClient() {
        assertThat(maps.findCapabilities(2084).allowsTeleport()).isFalse();
        assertThat(maps.findCapabilities(ASTRUB_START).allowsTeleport()).isTrue();
        assertThat(maps.findCapabilities(ASTRUB_START).allowsAggression()).isFalse();
        assertThat(maps.findCapabilities(999_999)).isEqualTo(MapCapabilities.NONE);
    }

    @Test
    void readsUseActionsOfCityPotionsScrollsGiftsAndFireworks() {
        JdbcItemTemplateRepository templates = new JdbcItemTemplateRepository(jdbc);
        assertThat(templates.findUseActions(6965)).containsExactly(new UseAction.Teleport(6159, 211));
        assertThat(templates.findUseActions(718)).containsExactly(new UseAction.LearnSpell(350));
        assertThat(templates.findUseActions(7521)).containsExactly(new UseAction.GiveItem(7518, 1));
        assertThat(templates.findUseActions(2240)).containsExactly(new UseAction.LaunchFirework(2900, 1));
        assertThat(templates.findUseActions(468)).isEmpty();
        assertThat(templates.findUseActions(1091)).containsExactly(new UseAction.ForgetSpellLevel(102));
        assertThat(templates.findUseActions(1587)).containsExactly(new UseAction.ForgetJob(2));
        assertThat(templates.findById(7802).orElseThrow().effects())
                .containsExactly(ItemEffect.fixed(124, 100), ItemEffect.fixed(811, 30));
        assertThat(templates.isTargetable(468)).isTrue();
        assertThat(templates.isTargetable(1587)).isFalse();
    }

    @Test
    void readsJobsWithTheirSkillsToolsAndExperience() {
        JdbcJobCatalog jobs = new JdbcJobCatalog(jdbc);

        assertThat(jobs.jobs()).hasSize(33);
        assertThat(jobs.job(2).orElseThrow().name()).isEqualTo("Bûcheron");
        assertThat(jobs.job(43).orElseThrow().baseJobId()).hasValue(17);
        assertThat(jobs.job(28).orElseThrow().isSpecialization()).as("farmer is a base job").isFalse();
        assertThat(jobs.experience().floorOf(2)).isEqualTo(50);
        assertThat(jobs.experience().floorOf(100)).isEqualTo(581_687);
        assertThat(jobs.experience().maxLevel()).isEqualTo(100);
        List<JobSkill> lumberjack = jobs.skillsOf(2);
        assertThat(lumberjack.getFirst()).isEqualTo(new JobSkill(6, 2, JobSkill.Kind.HARVEST, 1, 1, 2, true, 10));
        assertThat(lumberjack).filteredOn(skill -> !skill.isHarvest()).extracting(JobSkill::skillId)
                .containsExactly(101);
        assertThat(jobs.skillsOf(36)).filteredOn(JobSkill::isHarvest).allMatch(skill -> !skill.quantityGrows());
        assertThat(jobs.isTool(2, 454)).isTrue();
        assertThat(jobs.isTool(24, 454)).isFalse();
        assertThat(jobs.toolsOf(2)).contains(454).allMatch(tool -> jobs.isTool(2, tool));
        assertThat(jobs.recipesOf(101)).contains(new Recipe(2539, Map.of(473, 2, 476, 2)));
        assertThat(jobs.recipesOf(6)).as("cutting trees").isEmpty();
        assertThat(jobs.skill(6)).hasValueSatisfying(skill -> assertThat(skill.jobId()).isEqualTo(2));
        assertThat(jobs.resourcesOf(6)).as("cutting an ash tree gives ash wood").containsExactly(303);
        assertThat(jobs.resourcesOf(101)).as("workshops harvest nothing").isEmpty();
        assertThat(jobs.resourcesOf(127)).as("giant river fish").containsExactly(1779, 1794, 1801, 1847);
        assertThat(jobs.recipe(27, Map.of(285, 1, 311, 1))).as("bread: wheat flour and water").hasValue(468);
        assertThat(jobs.recipe(101, Map.of(473, 2, 476, 2))).hasValue(2539);
        assertThat(jobs.recipe(101, Map.of(285, 1, 311, 1))).as("not at the saw").isEmpty();
        assertThat(jobs.forgedItemType(1)).as("reforging daggers").hasValue(5);
        assertThat(jobs.forgedItemType(101)).isEmpty();
        assertThat(jobs.runes()).hasSize(48);
        assertThat(jobs.rune(1519)).hasValue(new ForgeRune(1519, 118, 1, 1));
        assertThat(jobs.potion(1345)).hasValue(new ForgePotion(1345, 99, 50));
    }

    @Test
    void jobMastersTeachTheirJob() {
        JdbcNpcRepository npcs = new JdbcNpcRepository(jdbc);

        assertThat(npcs.findAnswer(280).orElseThrow().actions())
                .startsWith(new AnswerAction.LearnJob(2));
        assertThat(npcs.findAnswer(322).orElseThrow().actions()).first().isEqualTo(new AnswerAction.LearnJob(24));
    }

    @Test
    void incarnamQuestsAreTakenAndAdvancedThroughTheirNpcDialogs() {
        JdbcQuestRepository quests = new JdbcQuestRepository(jdbc);
        JdbcNpcRepository npcs = new JdbcNpcRepository(jdbc);

        assertThat(quests.findQuest(183)).contains(new Quest(183, List.of(new QuestStep(348,
                List.of(QuestObjective.talkTo(756, 868)), QuestReward.NONE))));
        assertThat(quests.findQuest(184)).contains(new Quest(184, List.of(new QuestStep(349,
                List.of(QuestObjective.bring(757, 869, 289, 6), QuestObjective.bring(785, 869, 421, 6)),
                new QuestReward(250, 0, List.of(new QuestReward.Item(6897, 2), new QuestReward.Item(8537, 1)),
                        List.of())))));
        assertThat(quests.findQuestOfObjective(785)).map(Quest::id).contains(184);
        assertThat(quests.findQuest(1)).isEmpty();
        assertThat(quests.findGreetings(869)).containsExactly(
                new QuestGreeting(184, QuestGreeting.When.AVAILABLE, 3710),
                new QuestGreeting(184, QuestGreeting.When.ITEMS_BROUGHT, 3722),
                new QuestGreeting(184, QuestGreeting.When.ONGOING, 3712),
                new QuestGreeting(184, QuestGreeting.When.FINISHED, 3711));

        assertThat(npcs.findQuestion(3706).orElseThrow().answers()).containsExactly(3248);
        assertThat(npcs.findAnswer(3248).orElseThrow().actions()).containsExactly(new AnswerAction.StartQuest(183),
                new AnswerAction.AskQuestion(3707));
        assertThat(npcs.findAnswer(3253).orElseThrow().actions()).containsExactly(
                new AnswerAction.GiveExperience(20), new AnswerAction.CompleteObjective(756),
                new AnswerAction.EndDialog());
        assertThat(npcs.findQuestion(3713)).isPresent();
    }

    @Test
    void theImportedQuestsAreGivenByTheirNpcs() {
        JdbcQuestRepository quests = new JdbcQuestRepository(jdbc);
        JdbcNpcRepository npcs = new JdbcNpcRepository(jdbc);

        assertThat(quests.findQuest(185)).contains(new Quest(185, List.of(new QuestStep(350,
                List.of(QuestObjective.bring(758, 870, 311, 4)), new QuestReward(75, 25, List.of(), List.of())))));
        assertThat(npcs.findAnswer(3258).orElseThrow().actions()).contains(new AnswerAction.StartQuest(185));
        // Tenva Lakruche pose la question de départ tant que la quête n'est pas commencée.
        assertThat(quests.findGreetings(870)).contains(new QuestGreeting(185, QuestGreeting.When.AVAILABLE, 3718));
        assertThat(npcs.findQuestion(3718).orElseThrow().answers()).contains(3258);
        assertThat(quests.findGreetings(857)).contains(new QuestGreeting(181, QuestGreeting.When.ONGOING, 3655,
                new QuestGreeting.Audience(343, 0, 0, 0, 0, 0)));
        // La prison, 39 cartes : n'importe laquelle convient.
        assertThat(quests.findQuestOfObjective(284).orElseThrow().stepOf(284).orElseThrow().objectives())
                .filteredOn(objective -> objective.id() == 284).singleElement()
                .satisfies(objective -> assertThat(objective.mapIds()).hasSize(39));
        assertThat(quests.completedByDialog(756)).isTrue();
        assertThat(quests.completedByDialog(758)).isFalse();
    }

    @Test
    void theFirstQuestAsksEachBreedForItsOwnFight() {
        JdbcQuestRepository quests = new JdbcQuestRepository(jdbc);
        Quest firstWeapons = quests.findQuest(172).orElseThrow();

        for (Breed breed : Breed.values()) {
            assertThat(firstWeapons.forBreed(breed).steps().getFirst().objectives()).as(breed.name())
                    .extracting(QuestObjective::type)
                    .containsExactly(ObjectiveType.DEFEAT_IN_ONE_FIGHT, ObjectiveType.RETURN_TO_NPC);
            assertThat(quests.findGreetings(843)).as(breed.name())
                    .filteredOn(greeting -> greeting.audience().breedId() == breed.id()).hasSize(1);
        }
    }

    /** Chaque quête d'Incarnam se prend, en suivant les réponses proposées depuis un accueil « jamais commencée ». */
    @Test
    void everyIncarnamQuestCanBeTakenFromItsFirstGreeting() {
        JdbcQuestRepository quests = new JdbcQuestRepository(jdbc);
        JdbcNpcRepository npcs = new JdbcNpcRepository(jdbc);
        Map<Integer, Set<Integer>> taken = new HashMap<>();
        for (int npc : jdbc.queryForList("""
                SELECT DISTINCT g.npc_template_id FROM npc_quest_greetings g
                JOIN npc_placements p ON p.template_id = g.npc_template_id""", Integer.class)) {
            for (QuestGreeting greeting : quests.findGreetings(npc)) {
                if (greeting.when() == QuestGreeting.When.AVAILABLE) {
                    taken.computeIfAbsent(greeting.questId(), id -> new HashSet<>())
                            .addAll(questsTakenFrom(npcs, greeting.questionId()));
                }
            }
        }

        // 177 : son PNJ n'est pas posé ; 187 : le client n'en a pas les textes.
        IntStream.rangeClosed(172, 200).filter(quest -> quest != 177 && quest != 187)
                .forEach(quest -> assertThat(taken.get(quest)).as("quest " + quest).contains(quest));
    }

    private static Set<Integer> questsTakenFrom(JdbcNpcRepository npcs, int firstQuestion) {
        Set<Integer> taken = new HashSet<>();
        Set<Integer> asked = new HashSet<>(Set.of(firstQuestion));
        Deque<Integer> toAsk = new ArrayDeque<>(asked);
        while (!toAsk.isEmpty()) {
            for (int answer : npcs.findQuestion(toAsk.pop()).orElseThrow().answers()) {
                // Une réponse sans effet ferme le dialogue : la base ne la décrit pas.
                for (AnswerAction action : npcs.findAnswer(answer).map(NpcAnswer::actions).orElse(List.of())) {
                    switch (action) {
                        case AnswerAction.StartQuest start -> taken.add(start.questId());
                        case AnswerAction.StartNextQuest next -> taken.addAll(next.questIds());
                        case AnswerAction.AskQuestion next -> {
                            if (asked.add(next.questionId())) {
                                toAsk.push(next.questionId());
                            }
                        }
                        default -> { }
                    }
                }
            }
        }
        return taken;
    }

    /**
     * Les réponses importées avaient perdu leur dernier chiffre : « Demander le contenu de la liste » partout. Farle, lui,
     * continue de parler de son métier pendant sa quête.
     */
    @Test
    void noDialogOffersAnAnswerWithATruncatedNumber() {
        assertThat(jdbc.queryForObject("""
                SELECT COUNT(*) FROM dialog_question_answers
                WHERE question_id >= 1000 AND answer_id * 8 < question_id
                  AND NOT (question_id IN (4256, 4258) AND answer_id IN (270, 272))""", Integer.class)).isZero();
    }

    @Test
    void readsTheWholeEncyclopediaInOneGo() {
        EncyclopediaSource.Snapshot snapshot = new JdbcEncyclopediaSource(jdbc).load();

        EncyclopediaSource.MonsterRow gobball = snapshot.monsters().stream().filter(monster -> monster.id() == 101)
                .findFirst().orElseThrow();
        assertThat(gobball.name()).isEqualTo("Bouftou");
        assertThat(gobball.grades()).hasSize(5);
        assertThat(gobball.grades().getFirst().life()).isPositive();
        assertThat(snapshot.items()).hasSizeGreaterThan(5000);
        assertThat(snapshot.itemTypes()).isNotEmpty();
        EncyclopediaSource.SetRow gobballSet = snapshot.sets().stream().filter(set -> set.id() == 1)
                .findFirst().orElseThrow();
        assertThat(gobballSet.itemIds()).contains(2411, 2425, 2414);
        assertThat(gobballSet.bonuses()).containsKey(2);
        assertThat(snapshot.drops()).anySatisfy(drop -> assertThat(drop.monsterId()).isEqualTo(101));
        assertThat(snapshot.ingredients()).isNotEmpty();
        assertThat(snapshot.recipeJobs()).isNotEmpty();
        assertThat(snapshot.spawns()).anySatisfy(spawn -> assertThat(spawn.monsterId()).isEqualTo(101));
    }

    @Test
    void everyEquipmentDropsOnlyWhenTheServerAsksForAllItems() {
        int gobballBoss = 147;
        int levelHundredBoots = 6713;
        MonsterLoot usual = new JdbcCombatDataRepository(jdbc).findMonsterLoot(gobballBoss);
        MonsterLoot everything = new JdbcCombatDataRepository(jdbc, DropScope.ALL_ITEMS).findMonsterLoot(gobballBoss);

        // Coupé : le butin de la 1.29. Activé : le même, aux mêmes taux, et les équipements de son niveau en plus.
        assertThat(everything.drops()).containsAll(usual.drops()).hasSizeGreaterThan(usual.drops().size() + 100);
        assertThat(new JdbcEncyclopediaSource(jdbc).load().drops()).hasSize(countDrops("PERMANENT"))
                .noneMatch(drop -> drop.itemId() == levelHundredBoots);
        assertThat(new JdbcEncyclopediaSource(jdbc, DropScope.ALL_ITEMS).load().drops())
                .hasSize(countDrops("PERMANENT") + countDrops("ALL_ITEMS"))
                .anyMatch(drop -> drop.itemId() == levelHundredBoots);
    }

    @Test
    void addedDropsFollowTheLevelOfTheMonsterOrItsFamily() {
        String owners = "SELECT monster_id FROM monster_drops WHERE item_template_id = ? AND availability = 'ALL_ITEMS'";
        // Amulette du Bouftou : les Bouftous, même loin de son niveau, et eux seuls.
        assertThat(jdbc.queryForList(owners, Integer.class, 2425)).contains(147, 148)
                .isSubsetOf(101, 134, 147, 148, 149, 671, 793);
        // Lorsotheuses (niveau 100, sans panoplie) : des monstres de niveau 95 à 105.
        assertThat(jdbc.queryForList("""
                SELECT (MIN(g.level) + MAX(g.level)) / 2 FROM monster_grades g
                JOIN monster_drops d ON d.monster_id = g.monster_id
                WHERE d.item_template_id = 6713 AND d.availability = 'ALL_ITEMS' GROUP BY g.monster_id""",
                Integer.class)).isNotEmpty().allSatisfy(level -> assertThat(level).isBetween(95, 105));
        assertThat(jdbc.queryForObject("""
                SELECT COUNT(*) FROM monster_drops d JOIN item_templates i ON i.id = d.item_template_id
                WHERE d.availability = 'ALL_ITEMS' AND i.type_id NOT IN (18, 23)
                AND (percent < 0.2 OR percent > 2 OR threshold > 0 OR max_per_fight <> 1)""", Integer.class)).isZero();
    }

    @Test
    void petsDropEverywhereAndDofusOnStrongMonstersWhenAllItemsDrop() {
        String added = """
                SELECT DISTINCT i.id FROM item_templates i JOIN monster_drops d ON d.item_template_id = i.id
                WHERE i.type_id = ? AND d.availability = 'ALL_ITEMS'""";
        int pet = 18;
        int dofus = 23;

        // Les onze Dofus, et tous les familiers qu'on élève, sans ceux d'apparat ni ceux des maîtres du jeu.
        assertThat(jdbc.queryForList(added, Integer.class, dofus)).hasSize(11);
        assertThat(jdbc.queryForList(added, Integer.class, pet)).doesNotContain(6894, 6895)
                .containsAll(jdbc.queryForList("""
                        SELECT p.template_id FROM pets p JOIN item_templates i ON i.id = p.template_id
                        WHERE i.type_id = 18""", Integer.class))
                .doesNotContainAnyElementsOf(jdbc.queryForList("SELECT template_id FROM item_cosmetics", Integer.class));
        assertThat(jdbc.queryForObject("""
                SELECT MIN(m.level) FROM (SELECT monster_id, (MIN(level) + MAX(level)) / 2 AS level
                                          FROM monster_grades GROUP BY monster_id) m
                JOIN monster_drops d ON d.monster_id = m.monster_id JOIN item_templates i ON i.id = d.item_template_id
                WHERE i.type_id = 23 AND d.availability = 'ALL_ITEMS'""", Integer.class)).isEqualTo(150);
        // Le Dofus Pourpre du Minotoror garde son taux et son seuil.
        MonsterLoot minotoror = new JdbcCombatDataRepository(jdbc, DropScope.ALL_ITEMS).findMonsterLoot(121);
        assertThat(minotoror.drops()).contains(new MonsterLoot.Drop(694, 0.02, 800, 1));
    }

    /** Aucun équipement fabriqué ou de panoplie n'est oublié, hors apparat et armes éthérées. */
    @Test
    void everyEquipmentHasAMonsterWhenAllItemsDrop() {
        assertThat(jdbc.queryForList("""
                SELECT i.name FROM item_templates i JOIN item_types t ON t.id = i.type_id
                WHERE t.super_type_id IN (1, 2, 3, 4, 5, 7, 10, 11) AND i.type_id NOT IN (20, 21, 114)
                AND (i.id IN (SELECT item_template_id FROM recipe_ingredients)
                     OR i.id IN (SELECT item_template_id FROM item_set_items))
                AND i.id IN (SELECT template_id FROM item_template_effects)
                AND i.id NOT IN (SELECT template_id FROM item_template_effects WHERE effect_id = 812)
                AND i.id NOT IN (SELECT template_id FROM item_cosmetics)
                AND i.id NOT IN (SELECT item_template_id FROM monster_drops)""", String.class)).isEmpty();
    }

    private static int countDrops(String availability) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM monster_drops WHERE availability = ?", Integer.class,
                availability);
    }

    /** L'encyclopédie du client montre les butins que tirent les combats, ni plus ni moins (d, plus e en all-items). */
    @ParameterizedTest
    @EnumSource(DropScope.class)
    void theClientEncyclopediaShowsTheLootOfTheFights(DropScope scope) {
        String text = new JdbcBestiaryText(jdbc).write();
        JdbcCombatDataRepository fights = new JdbcCombatDataRepository(jdbc, scope);

        assertThat(LangSource.toText(LangSource.compile(text, 1))).isEqualTo(text);
        Map<Integer, Set<Integer>> owners = new HashMap<>();
        Matcher monster = Pattern.compile("BST\\[(\\d+)] = \\{(.*)};").matcher(text);
        int monsters = 0;
        while (monster.find()) {
            int id = Integer.parseInt(monster.group(1));
            monsters++;
            Matcher loot = Pattern.compile((scope == DropScope.ALL_ITEMS ? "\\b[de]" : "\\bd") + ": \"([^\"]*)\"")
                    .matcher(monster.group(2));
            List<MonsterLoot.Drop> shown = new ArrayList<>();
            while (loot.find()) {
                for (String drop : loot.group(1).split(",")) {
                    String[] values = drop.split(":");
                    shown.add(new MonsterLoot.Drop(Integer.parseInt(values[0]), Double.parseDouble(values[1]),
                            Integer.parseInt(values[2]), Integer.parseInt(values[3])));
                    owners.computeIfAbsent(Integer.parseInt(values[0]), key -> new HashSet<>()).add(id);
                }
            }
            assertThat(shown).as("drops of monster %d", id)
                    .containsExactlyInAnyOrderElementsOf(fights.findMonsterLoot(id).drops().stream()
                            .map(drop -> new MonsterLoot.Drop(drop.itemTemplateId(), drop.percent(), drop.threshold(),
                                    drop.max())).toList());
        }
        assertThat(monsters).isGreaterThan(500);

        Map<Integer, Set<Integer>> shownOwners = new HashMap<>();
        Matcher item = Pattern.compile((scope == DropScope.ALL_ITEMS ? "BS[DE]" : "BSD")
                + "\\[(\\d+)] = \"([^\"]*)\";").matcher(text);
        while (item.find()) {
            Set<Integer> ids = new HashSet<>();
            for (String id : item.group(2).split(",")) {
                ids.add(Integer.parseInt(id));
            }
            shownOwners.computeIfAbsent(Integer.parseInt(item.group(1)), key -> new HashSet<>()).addAll(ids);
        }
        assertThat(shownOwners).isEqualTo(owners);
    }

    @Test
    void theClientEncyclopediaDescribesTheMonsters() {
        String text = new JdbcBestiaryText(jdbc).write();

        String gobball = text.lines().filter(line -> line.startsWith("BST[101] =")).findFirst().orElseThrow();
        MonsterGradeStats stats = new JdbcCombatDataRepository(jdbc).findMonsterGrades(101).getFirst();
        assertThat(gobball).contains("g1: \"").contains("s1: \"").contains("{a: \"");
        Matcher grade = Pattern.compile("g1: \"([^\"]*)\"").matcher(gobball);
        assertThat(grade.find()).isTrue();
        assertThat(grade.group(1).split(",")).hasSize(12)
                .startsWith(Integer.toString(stats.level()), Integer.toString(stats.life()));
    }

    @Test
    void petsKnowWhatTheyEatAndWhatTheyBecomeWhenTheyDie() {
        JdbcItemTemplateRepository templates = new JdbcItemTemplateRepository(jdbc);

        PetDiet bwak = templates.findById(2077).orElseThrow().diet().orElseThrow();
        assertThat(bwak.power()).isEqualTo(80);
        assertThat(bwak.mealTimes()).contains(new PetDiet.MealTimes(Duration.ofHours(11), Duration.ofHours(36)));
        assertThat(bwak.ghostTemplateId()).hasValue(7542);
        assertThat(bwak.mealOf(templates.findById(287).orElseThrow())).map(PetFood::effectId).contains(118);
        PetDiet bouloute = templates.findById(8151).orElseThrow().diet().orElseThrow();
        assertThat(bouloute.mealTimes()).isEmpty();
        assertThat(bouloute.foods()).contains(new PetFood(125, PetFood.Kind.MONSTER, 101, 50));
        assertThat(templates.findById(2411).orElseThrow().diet()).isEmpty();
        assertThat(bwak.certificateTemplateId()).hasValue(2098);

        List<Integer> pets = jdbc.queryForList("SELECT template_id FROM pets", Integer.class);
        assertThat(pets).hasSize(58).allSatisfy(id -> {
            ItemTemplate pet = templates.findById(id).orElseThrow();
            pet.diet().orElseThrow().ghostTemplateId().ifPresent(ghost -> {
                assertThat(templates.findById(ghost)).isPresent();
                assertThat(pet.effects()).as(pet.name()).anyMatch(effect -> effect.effectId() == Pets.LIFE_EFFECT);
            });
        });
    }

    /** Le client affiche les niveaux de sa lang ; le serveur calcule l'expérience avec les siens. */
    @Test
    void monsterGradesHaveTheLevelsTheClientShows() throws IOException {
        Pattern monster = Pattern.compile("^M\\[(\\d+)] = ");
        Pattern grade = Pattern.compile("\\bg(\\d+): \\{[^}]*?r: \\[[^]]*], l: (\\d+)}");
        List<String> wrong = new ArrayList<>();
        int compared = 0;
        for (String line : Files.readAllLines(Path.of("..", "lang", "text", "monsters_fr.txt"))) {
            Matcher found = monster.matcher(line);
            // Dopeuls (160 à 169) : absents des cartes, leurs caractéristiques restent à revoir.
            if (!found.find() || Integer.parseInt(found.group(1)) / 10 == 16) {
                continue;
            }
            int monsterId = Integer.parseInt(found.group(1));
            Map<Integer, Integer> levels = new HashMap<>();
            jdbc.query("SELECT grade, level FROM monster_grades WHERE monster_id = ?",
                    row -> {
                        levels.put(row.getInt(1), row.getInt(2));
                    }, monsterId);
            Matcher shown = grade.matcher(line);
            while (shown.find()) {
                Integer level = levels.get(Integer.parseInt(shown.group(1)));
                if (level != null) {
                    compared++;
                    if (level != Integer.parseInt(shown.group(2))) {
                        wrong.add(monsterId + " grade " + shown.group(1) + ": " + level + " vs " + shown.group(2));
                    }
                }
            }
        }
        assertThat(compared).isGreaterThan(5_000);
        assertThat(wrong).isEmpty();
    }

    /** Archimonstre et monstre de base partagent apparence et niveaux : le premier rapporte le double. */
    @Test
    void archmonstersGiveTwiceTheExperienceOfTheirBaseMonster() throws IOException {
        Pattern monster = Pattern.compile("^M\\[(\\d+)] = .*?\\bb: (\\d+), g: (\\d+)");
        int archmonsterRace = 78;
        Map<Integer, List<Integer>> baseMonsters = new HashMap<>();
        Map<Integer, Integer> archmonsters = new HashMap<>();
        for (String line : Files.readAllLines(Path.of("..", "lang", "text", "monsters_fr.txt"))) {
            Matcher found = monster.matcher(line);
            if (found.find()) {
                int id = Integer.parseInt(found.group(1));
                int appearance = Integer.parseInt(found.group(3));
                if (Integer.parseInt(found.group(2)) == archmonsterRace) {
                    archmonsters.put(id, appearance);
                } else {
                    baseMonsters.computeIfAbsent(appearance, key -> new ArrayList<>()).add(id);
                }
            }
        }
        String query = "SELECT grade || ':' || level || ':' || (experience * ?) FROM monster_grades WHERE monster_id = ?";
        assertThat(archmonsters).hasSize(286).allSatisfy((id, appearance) -> {
            List<String> given = jdbc.queryForList(query, String.class, 1, id);
            assertThat(given).as("archmonster %d", id).hasSize(5).noneMatch(grade -> grade.endsWith(":0"));
            assertThat(baseMonsters.get(appearance)).as("base monsters of %d", id)
                    .anyMatch(base -> jdbc.queryForList(query, String.class, 2, base).containsAll(given));
        });
    }

    @Test
    void theLanceChaferGivesItsOfficialExperience() {
        assertThat(new JdbcCombatDataRepository(jdbc).findMonsterGrades(290))
                .extracting(MonsterGradeStats::level, MonsterGradeStats::life, MonsterGradeStats::experience)
                .containsExactly(tuple(40, 390, 8500), tuple(42, 410, 9000), tuple(44, 430, 9500),
                        tuple(46, 450, 10000), tuple(48, 470, 10500));
    }

    @Test
    void placedMonstersHaveTheirOwnCharacteristics() {
        // La valeur passe-partout de l'ancien dump ; restent ceux que StarLoco n'a pas remplis non plus,
        // dont ceux de l'île de Nowel et trois hors-la-loi des avis de recherche, et deux compagnons du Maître Corbac.
        assertThat(jdbc.queryForObject("""
                SELECT COUNT(DISTINCT monster_id) FROM monster_grades
                WHERE grade = 1 AND strength = 80 AND wisdom = 0 AND intelligence = 80 AND chance = 80 AND agility = 0
                AND (monster_id IN (SELECT monster_id FROM map_monster_candidates)
                     OR monster_id IN (SELECT monster_id FROM fixed_monster_group_members))""", Integer.class))
                .isLessThan(48);
        assertThat(new JdbcCombatDataRepository(jdbc).findMonsterGrades(31))
                .extracting(MonsterGradeStats::characteristics)
                .containsOnly(new MonsterGradeStats.MonsterCharacteristics(10, 0, 0, 0, 0));
        MonsterGradeStats gobball = new JdbcCombatDataRepository(jdbc).findMonsterGrades(101).getLast();
        assertThat(gobball.life()).isEqualTo(120);
        assertThat(gobball.characteristics())
                .isEqualTo(new MonsterGradeStats.MonsterCharacteristics(140, 30, 0, 0, 35, 5, 0, 0));
    }

    /** Ils avaient 10 points de vie, aucun sort et un seul PA. */
    @Test
    void theZothsOfTheVillageCanFight() {
        for (int zoth : List.of(1099, 1100, 1101, 1102, 1103, 1104, 1106, 1107)) {
            assertThat(new JdbcCombatDataRepository(jdbc).findMonsterGrades(zoth)).as("zoth %d", zoth).isNotEmpty()
                    .allSatisfy(grade -> {
                        assertThat(grade.life()).isGreaterThan(1000);
                        assertThat(grade.actionPoints()).isGreaterThanOrEqualTo(10);
                        assertThat(grade.spells()).isNotEmpty();
                    });
        }
    }

    @Test
    void placedMonstersCanAffordAtLeastOneOfTheirSpells() {
        // Restent à part : Ecureuil Chenapan, Poutch Ingball (cible), Cochon de Farle.
        assertThat(jdbc.queryForList("""
                SELECT DISTINCT stats.monster_id FROM monster_grades stats
                JOIN monster_grade_spells known ON known.monster_id = stats.monster_id AND known.grade = stats.grade
                JOIN spell_levels spell ON spell.spell_id = known.spell_id AND spell.grade = known.spell_level
                WHERE stats.monster_id IN (SELECT monster_id FROM map_monster_candidates)
                   OR stats.monster_id IN (SELECT monster_id FROM fixed_monster_group_members)
                GROUP BY stats.monster_id, stats.grade
                HAVING MIN(spell.action_points) > stats.action_points""", Integer.class))
                .containsExactlyInAnyOrder(395, 494, 603);
    }

    @Test
    void eachDofusDropsAtItsOwnRate() {
        String query = "SELECT percent FROM monster_drops WHERE monster_id = ? AND item_template_id = ?";
        assertThat(jdbc.queryForObject(query, Double.class, 113, 739)).as("Turquoise").isEqualTo(0.02);
        assertThat(jdbc.queryForObject(query, Double.class, 107, 737)).as("Emeraude").isEqualTo(0.02);
        assertThat(jdbc.queryForObject(query, Double.class, 121, 694)).as("Pourpre").isEqualTo(0.02);
        assertThat(jdbc.queryForObject(query, Double.class, 854, 6980)).as("Vulbis").isEqualTo(0.005);
    }

    @Test
    void equipmentHasItsOfficialBonuses() {
        String query = "SELECT effect_id || ':' || min_value || '-' || max_value FROM item_template_effects "
                + "WHERE template_id = ?";
        assertThat(jdbc.queryForList(query, String.class, 3715)).as("Dague de Fobep").contains("125:110-110");
        assertThat(jdbc.queryForList(query, String.class, 8963)).as("Patte d'Ecaflip").contains("118:41-70");
        assertThat(jdbc.queryForList(query, String.class, 8088)).as("Baguette Gyver").contains("100:26-33");
        assertThat(jdbc.queryForList(query, String.class, 8325)).as("Coiffe du Mominotor").hasSize(7);
    }
}
