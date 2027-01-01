package fr.emu129.temporis.parchomancy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.emu129.domain.bot.BotTower;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.fight.AddedMap;
import fr.emu129.domain.fight.ArrangedFight;
import fr.emu129.domain.fight.FightPlaces;
import fr.emu129.domain.fight.MonsterScript;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.ItemConditions;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.PetDiet;
import fr.emu129.domain.item.StatEffect;
import fr.emu129.domain.item.UseAction;
import fr.emu129.domain.item.UseRule;
import fr.emu129.domain.monster.DropCondition;
import fr.emu129.domain.monster.MonsterGradeStats;
import fr.emu129.domain.monster.MonsterLoot;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.monster.Resistances;
import fr.emu129.domain.monster.SummonedMonster;
import fr.emu129.domain.npc.AnswerAction;
import fr.emu129.domain.npc.DialogPassage;
import fr.emu129.domain.npc.NpcAnswer;
import fr.emu129.domain.npc.NpcBarter;
import fr.emu129.domain.npc.NpcQuestion;
import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.npc.NpcTemplate;
import fr.emu129.domain.npc.NpcTokenSale;
import fr.emu129.domain.quest.ObjectiveType;
import fr.emu129.domain.quest.Quest;
import fr.emu129.domain.quest.QuestObjective;
import fr.emu129.domain.quest.QuestReward;
import fr.emu129.domain.quest.QuestStep;
import fr.emu129.domain.scene.ExitGuard;
import fr.emu129.domain.scene.NpcVeil;
import fr.emu129.domain.scene.StepWatcher;
import fr.emu129.domain.scene.Teleporter;
import fr.emu129.domain.scene.TouchWatcher;
import fr.emu129.domain.world.MapCell;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.plugin.api.PluginMonsters;
import fr.emu129.plugin.api.PluginPlayers;
import fr.emu129.plugin.api.PluginSettings;
import fr.emu129.plugin.api.PluginStorage;
import fr.emu129.plugin.api.PluginWorld;
import fr.emu129.temporis.common.SeasonProgress;

/** La tour se tient : tout ce qu'elle cite existe, et le client sait le nommer. */
class ChallengeTowerTest {

    private static final int BANKER = 100;
    private static final int KIRDOR_QUESTION = 205021;

    private final RecordedWorld world = new RecordedWorld();
    private static final Set<Integer> GAME_DOFUS = Set.of(737, 694, Parchouette.ITEM);
    /** Pains et bourses de kamas : des objets du jeu, dans les coffres. */
    private static final Set<Integer> GAME_LOOT = Set.of(521, 8425);
    /** Ceux dont la saison change les effets, et dont le jeu garde le nom. */
    private static final Set<Integer> REDEFINED = Set.of(7043, 7112, 8574);
    private static final int LAST_FLOOR = 42;
    private static final int RECYCLER = 20507;
    private static final int PARCHOTON = 20504;
    private static final int MERCHANT = 20508;

    private static final List<String> NEWS = new ArrayList<>();
    private static final List<String> TOLD = new ArrayList<>();
    private static final PluginPlayers NOBODY = player(Set.of(), 0);

    private final ChallengeTower tower = ChallengeTower.read();

    private final InMemoryStorage storage = new InMemoryStorage();
    private final TowerDoors doors = doors(PluginSettings.EMPTY);

    private TowerDoors doors(PluginSettings settings) {
        return new TowerDoors(storage, NOBODY, settings);
    }

    private static TowerDoors opened(int... floors) {
        InMemoryStorage kept = new InMemoryStorage();
        IntStream.of(floors).forEach(floor -> kept.share("finder." + floor, "Trouveuse"));
        return new TowerDoors(kept, NOBODY, PluginSettings.EMPTY);
    }

    @BeforeEach
    void open() {
        tower.install(world, PluginSettings.EMPTY, NOBODY, doors, player -> 0);
    }

    @Test
    void aPageIsReadInTheTowerOnly() {
        assertThat(world.rules).containsOnlyKeys(20500, 20501, 20502, 20503).allSatisfy((page, rule) -> {
            assertThat(rule.allows(ChallengeTower.ENTRANCE.mapId())).isTrue();
            assertThat(rule.allows(7411)).isFalse();
            assertThat(rule.refusal()).contains("Tour des défis");
        });
    }

    @Test
    void theOwletIsAPetLikeAnyOther() {
        assertThat(tower.texts("items")).contains("I.u[13068] = {n: \"Parchouette\", t: 18").doesNotContain("ce: true");
    }

    @Test
    void everyDialogLeadsSomewhere() {
        assertThat(world.npcs.values()).filteredOn(NpcTemplate::talks).allSatisfy(npc -> assertThat(world.questions)
                .containsKey(npc.greetingQuestionId()));
        assertThat(world.questions.values()).extracting(Supplier::get).allSatisfy(question -> {
            assertThat(world.answers).containsKeys(question.answers().toArray(Integer[]::new));
            assertThat(question.redirects()).allSatisfy(redirect ->
                    assertThat(world.questions).containsKey(redirect.questionId()));
        });
        actions(AnswerAction.AskQuestion.class)
                .forEach(next -> assertThat(world.questions).containsKey(next.questionId()));
        actions(AnswerAction.StartQuest.class).forEach(start -> assertThat(world.quests).containsKey(start.questId()));
        actions(AnswerAction.GiveItem.class).filter(gift -> !GAME_DOFUS.contains(gift.templateId()))
                .forEach(gift -> assertThat(world.items).containsKey(gift.templateId()));
        assertThat(world.quests.values()).filteredOn(quest -> quest.id() != RelicTrade.QUEST && quest.id() != LeverRiddle.QUEST)
                .allSatisfy(quest -> assertThat(rewardsOf(quest)).isNotEmpty()
                        .allMatch(item -> GAME_LOOT.contains(item.templateId())
                                || world.items.containsKey(item.templateId())));
    }

    @Test
    void aFloorIsKnownByItsKeyThenFinishedByItsQuest() {
        PluginPlayers players = player(Set.of(20531, 20533), 20534);
        doors.open(TowerFloor.readAll().get(1), new CharacterId(1));

        TowerProgress progress = tower.progress(players, doors, new CharacterId(1));

        assertThat(progress.encode()).isEqualTo("2121" + "0".repeat(LAST_FLOOR - 4) + "||Trouveuse" + "|".repeat(LAST_FLOOR - 2));
        assertThat(progress.gauges()).containsExactly(new SeasonProgress.Gauge("TR2_PROGRESS_KEYS", 4, LAST_FLOOR),
                new SeasonProgress.Gauge("TR2_PROGRESS_FIGHTS", 1, 32),
                new SeasonProgress.Gauge("TR2_PROGRESS_FLOORS", 2, LAST_FLOOR));
    }

    @Test
    void theSeasonWindowKnowsEveryFloor() {
        assertThat(tower.texts("lang").lines()).hasSize(LAST_FLOOR).allSatisfy(line ->
                assertThat(line).matches("TR2_FLOOR_\\d+ = \"[^|\"]+\\|\\d+\\|\\d+\\|[^|\"]+\";"))
                .contains("TR2_FLOOR_2 = \"Sons of Lycanthropy|2333|9090|Toutes les histoires d'aventuriers commencent au même "
                        + "endroit : une taverne. Celle d'Astrub en a entendu de belles. Au plus rapide !\";");
    }

    @Test
    void everyInhabitantHasItsOwnPlace() {
        assertThat(world.spawns).extracting(NpcSpawn::position).doesNotHaveDuplicates();
        assertThat(world.spawns).extracting(NpcSpawn::templateId).contains(BANKER)
                .containsAll(world.npcs.keySet());
        Set<Object> doors = new HashSet<>();
        world.exits.forEach(exit -> doors.add(exit.location()));
        assertThat(world.exits).noneMatch(exit -> doors.contains(exit.destination()));
        assertThat(world.spawns).noneMatch(spawn -> doors.contains(spawn.position()));
    }

    @Test
    void lazarusWaitsForTheEndOfTheDungeonThenGivesTheFirstKey() {
        Quest quest = world.quests.get(LazarusQuest.ID);

        assertThat(quest.steps()).hasSize(3);
        assertThat(quest.steps().getFirst().objectives()).extracting(QuestObjective::type)
                .containsExactly(ObjectiveType.DISCOVER_MAP, ObjectiveType.RETURN_TO_NPC);
        assertThat(quest.steps().getFirst().reward().items()).containsExactly(new QuestReward.Item(20506, 1));
        assertThat(quest.steps().get(1).reward().items()).containsExactly(new QuestReward.Item(20531, 1));
        assertThat(quest.steps().getLast().objectives()).singleElement()
                .satisfies(last -> assertThat(last.monsterId()).isEqualTo(20457));
    }

    @Test
    void theStairsToAFloorOpenWithItsKey() {
        assertThat(world.guards).hasSize(2 * LAST_FLOOR);
        ExitGuard first = world.guards.get(TowerRoom.HALL.waysDown().getFirst());
        assertThat(first.refusal(new CharacterId(1))).hasValueSatisfying(reason -> assertThat(reason).contains("Kirdor"));

        List<TowerFloor> floors = TowerFloor.readAll();
        doors.open(floors.get(0), new CharacterId(1));
        doors.open(floors.get(1), new CharacterId(1));
        assertThat(first.refusal(new CharacterId(1))).as("opened for everyone").isEmpty();
        assertThat(world.guards.get(TowerRoom.ofFloor(1).waysDown().getFirst()).refusal(new CharacterId(1)))
                .hasValueSatisfying(reason -> assertThat(reason).contains("Réussissez d'abord"));
        assertThat(floors.get(1).refusal(Set.of(20531), doors)).isEmpty();
        assertThat(floors.get(2).refusal(Set.of(20532), doors)).isPresent();
    }

    @Test
    void everyRoomHasItsMapAndItsStairsAreWithinReach() {
        assertThat(world.maps.keySet()).hasSize(LAST_FLOOR + 7).contains(3573, 20500, 20501, 20542, 20550,
                20551, 20552, 20553);
        world.exits.stream().flatMap(exit -> Stream.of(exit.location(), exit.destination()))
                .filter(place -> world.maps.containsKey(place.mapId()) || !isAZaap(place)).forEach(this::assertReachable);
        world.spawns.stream().map(NpcSpawn::position).forEach(place -> {
            if (place.mapId() >= 20500) {
                assertThat(world.maps).containsKey(place.mapId());
            }
        });
    }

    /** Sans soleil, le joueur cherche la case à l'aveugle. */
    @Test
    void everyWayOutIsMarkedByASun() {
        world.exits.stream().map(Teleporter::location).forEach(place ->
                assertThat(objects(world.maps.get(place.mapId()), place.cellId())).as("sun at " + place).contains(1030));
    }

    /** Le client ne va jamais vers un obstacle : un clic sur l'objet n'enverrait rien (EMU129-415). */
    @Test
    void everyInteractiveObjectCanBeClicked() {
        List<MapPosition> objects = world.maps.values().stream().map(map -> map.place().map())
                .flatMap(map -> MapLayout.of(map).cells().stream().filter(MapCell::hasInteractiveObject)
                        .map(cell -> new MapPosition(map.id(), cell.id()))).toList();

        assertThat(objects).as("the crusher of the hall").contains(new MapPosition(20500, 237));
        assertThat(objects).allSatisfy(place -> assertThat(MapLayout.of(world.maps.get(place.mapId()).place().map())
                .isWalkable(place.cellId())).as("way to " + place).isTrue());
    }

    @Test
    void eachPortalLeadsToTheZaapOfItsColour() {
        assertThat(exitFrom(20551, 136)).as("yellow, Incarnam").isEqualTo(new MapPosition(10297, 199));
        assertThat(exitFrom(20551, 220)).as("green, Astrub").isEqualTo(new MapPosition(7411, 311));
        assertThat(exitFrom(20551, 139)).as("blue, Bonta").isEqualTo(new MapPosition(4263, 170));
        assertThat(exitFrom(20551, 229)).as("red, Brâkmar").isEqualTo(new MapPosition(5295, 561));
    }

    @Test
    void theHatchBringsBackDownThoseWithoutAChallenge() {
        assertThat(exitFrom(20552, 205)).isEqualTo(TowerRoom.PORTALS.entrance());
    }

    private MapPosition exitFrom(int mapId, int cell) {
        return world.exits.stream().filter(exit -> exit.location().equals(new MapPosition(mapId, cell)))
                .map(Teleporter::destination).findFirst().orElseThrow();
    }

    /** Les deux décors d'une cellule. */
    private static List<Integer> objects(AddedMap map, int cell) {
        int[] codes = map.place().map().cellData().substring(cell * 10, cell * 10 + 10).chars()
                .map("abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_"::indexOf).toArray();
        return List.of(((codes[0] & 4) << 11) + ((codes[4] & 1) << 12) + (codes[5] << 6) + codes[6],
                ((codes[0] & 2) << 12) + ((codes[7] & 1) << 12) + (codes[8] << 6) + codes[9]);
    }

    /** Où mènent les portails : les zaaps d'Incarnam, d'Astrub, de Bonta et de Brâkmar, que la saison n'ajoute pas. */
    private static boolean isAZaap(MapPosition place) {
        return Set.of(new MapPosition(10297, 199), new MapPosition(7411, 311), new MapPosition(4263, 170),
                new MapPosition(5295, 561)).contains(place);
    }

    /** Une cellule où l'on marche : le troisième caractère de sa description dit comment. */
    private void assertReachable(MapPosition place) {
        AddedMap map = world.maps.get(place.mapId());
        assertThat(map).as("map " + place.mapId()).isNotNull();
        int movement = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_"
                .indexOf(map.place().map().cellData().charAt(place.cellId() * 10 + 2)) >> 3;
        assertThat(movement).as("movement at " + place).isEqualTo(4);
    }

    private static PluginPlayers player(Set<Integer> finished, int carriedItem) {
        return new PluginPlayers() {
            @Override
            public Set<Integer> startedQuests(CharacterId character) {
                throw new UnsupportedOperationException();
            }

            @Override
            public Set<Integer> finishedQuests(CharacterId character) {
                return finished;
            }

            @Override
            public int carried(CharacterId character, int itemTemplateId) {
                return itemTemplateId == carriedItem ? 1 : 0;
            }

            @Override
            public Map<EquipmentSlot, Integer> equipped(CharacterId character) {
                return Map.of();
            }

            @Override
            public int level(CharacterId character) {
                throw new UnsupportedOperationException();
            }

            @Override
            public int jobLevels(CharacterId character) {
                throw new UnsupportedOperationException();
            }

            @Override
            public boolean meets(CharacterId character, ItemConditions conditions) {
                throw new UnsupportedOperationException();
            }

            @Override
            public void give(CharacterId character, int itemTemplateId, int quantity) {
                throw new UnsupportedOperationException();
            }

            @Override
            public void take(CharacterId character, int itemTemplateId, int quantity) {
                throw new UnsupportedOperationException();
            }

            @Override
            public String nameOf(CharacterId character) {
                return "Trouveuse";
            }

            @Override
            public void teach(CharacterId character, int spellId) {
            }

            @Override
            public void startQuest(CharacterId character, int questId) {
                throw new UnsupportedOperationException();
            }

            @Override
            public void completeObjective(CharacterId character, int objectiveId) {
                throw new UnsupportedOperationException();
            }

            @Override
            public boolean hurt(CharacterId character, int percent) {
                throw new UnsupportedOperationException();
            }

            @Override
            public void tell(CharacterId character, String text) {
                TOLD.add(text);
            }

            @Override
            public void announce(String text) {
                NEWS.add(text);
            }
        };
    }

    @Test
    void aKeyOpensItsFloorForEveryoneAndForGood() {
        TowerFloor second = TowerFloor.readAll().get(1);
        NEWS.clear();
        AnswerAction.Custom opening = (AnswerAction.Custom) world.answers.get(205202).actions().get(1);

        opening.effect().accept(new CharacterId(1));
        opening.effect().accept(new CharacterId(2));

        assertThat(NEWS).singleElement().satisfies(news -> assertThat(news).startsWith("Trouveuse ").contains("étage 2")
                .contains(second.name()));
        assertThat(new TowerDoors(storage, NOBODY, PluginSettings.EMPTY).finderOf(2)).as("kept").contains("Trouveuse");
        NpcQuestion kirdor = world.questions.get(KIRDOR_QUESTION).get();
        assertThat(kirdor.answers()).contains(205201, 205302).doesNotContain(205202);
        assertThat(kirdor.conditionsOf(205302).expression()).isEqualTo("Qf=20531&Qf!20532");
        NpcQuestion chest = world.questions.get(206002).get();
        assertThat(chest.redirects()).containsExactly(new NpcQuestion.Redirect(ItemConditions.NONE, 206702));
        assertThat(world.questions.get(206702).get().values()).containsExactly("Trouveuse");
        assertThat(world.answers.get(205202).actions()).contains(new AnswerAction.GiveItem(PARCHOTON, 100));
        assertThat(world.answers.get(205201).actions()).as("the first key is given")
                .noneMatch(AnswerAction.GiveItem.class::isInstance);
    }

    @Test
    void everyoneBringsTheWoolOfTheThirdFloor() {
        TowerDoors few = doors(new PluginSettings(Map.of("collection-3", "20")));
        RecordedWorld small = new RecordedWorld();
        tower.install(small, PluginSettings.EMPTY, NOBODY, few, player -> 0);
        assertThat(small.questions.get(205403).get().answers()).containsExactly(206430, 206431, 206432, 205165);
        assertThat(small.answers.get(206430).actions()).element(1).isInstanceOfSatisfying(AnswerAction.Pay.class, wool ->
                assertThat(wool.items()).containsExactly(new DialogPassage.RequiredItem(384, 10, true)));

        AnswerAction.Custom gift = (AnswerAction.Custom) small.answers.get(206430).actions().get(2);
        gift.effect().accept(new CharacterId(1));
        assertThat(small.questions.get(205403).get().values()).containsExactly("20", "10");
        gift.effect().accept(new CharacterId(2));

        assertThat(small.questions.get(205403).get().answers()).containsExactly(205603, 205165);
    }

    @Test
    void theFirstKeyOpensTheFirstFloorOnce() {
        int key = 20531;

        NpcQuestion kirdor = world.questions.get(KIRDOR_QUESTION).get();
        assertThat(kirdor.answers()).startsWith(205201).doesNotContain(205301);
        assertThat(kirdor.conditionsOf(205201).expression()).isEqualTo("PO=20531");
        assertThat(world.answers.get(205201).actions().getFirst()).isInstanceOfSatisfying(AnswerAction.Pay.class,
                price -> assertThat(price.items()).singleElement().satisfies(item -> {
                    assertThat(item.templateId()).isEqualTo(key);
                    assertThat(item.consumed()).isTrue();
                }));
    }

    @Test
    void theFloorAsksForEveryChampionOfItsFight() {
        AnswerAction.StartFight fight = (AnswerAction.StartFight) world.answers.get(205601).actions().getLast();
        assertThat(world.quests.get(20531).firstStep().objectives()).singleElement().satisfies(objective -> {
            assertThat(objective.monsterId()).isEqualTo(fight.fight().monsters().getFirst().monsterId());
            assertThat(objective.quantity()).isEqualTo(fight.fight().monsters().size()).isEqualTo(4);
        });
    }

    @Test
    void everyFloorIsWonByItsOwnTrialAndLeadsToTheNextKey() {
        for (int floor = 1; floor <= LAST_FLOOR; floor++) {
            int quest = 20530 + floor;
            assertThat(world.quests).containsKey(quest);
            boolean championsInTheRoom = TowerFloor.readAll().get(floor - 1).beginsOnArrival();
            if (championsInTheRoom || world.watchers.containsKey(20500 + floor)) {
                assertThat(world.questions.get(205400 + floor).get().answers()).containsExactly(205165);
                continue;
            }
            NpcAnswer accepted = world.answers.get(205600 + floor);
            assertThat(accepted.actions()).as("floor " + floor).isNotEmpty();
            if (world.quests.get(quest).firstStep().objectives().getFirst().type() == ObjectiveType.FREE_TEXT) {
                int objective = world.quests.get(quest).firstStep().objectives().getFirst().id();
                int won = 205500 + floor;
                assertThat(world.answers.values()).filteredOn(answer -> answer.actions().contains(
                        new AnswerAction.CompleteObjective(objective))).as("floor " + floor).singleElement()
                        .satisfies(answer -> assertThat(answer.actions()).endsWith(new AnswerAction.AskQuestion(won)));
            }
        }
        assertThat(world.quests).doesNotContainKey(20531 + LAST_FLOOR);
        assertThat(tower.texts("lang")).contains("Toutes les histoires d'aventuriers");
        assertThat(tower.texts("dialog")).contains("mais je vous ai à l'oeil.");
    }

    @Test
    void aHiddenKeyWaitsForWhoeverDefeatedTheFloorBefore() {
        List<HiddenKey> keys = TowerFloor.readAll().stream().flatMap(floor -> floor.key().stream()).toList();
        assertThat(keys).extracting(HiddenKey::floor).hasSize(LAST_FLOOR - 1);
        for (int floor : keys.stream().filter(key -> key.hideout() instanceof HiddenKey.Hideout.Chest)
                .map(HiddenKey::floor).toList()) {
            NpcQuestion chest = world.questions.get(206000 + floor).get();
            ItemConditions deserved = ItemConditions.parse("Qf=%d&PO!%d"
                    .formatted(20529 + floor, 20530 + floor));
            assertThat(chest.redirects()).containsExactly(new NpcQuestion.Redirect(deserved, 206200 + floor));
            assertThat(world.questions.get(206200 + floor).get().conditionsOf(206300 + floor)).isEqualTo(deserved);
            assertThat(world.answers.get(206300 + floor).actions())
                    .contains(new AnswerAction.GiveItem(20530 + floor, 1));
        }
        assertThat(world.npcs).containsKey(20702).doesNotContainKeys(20701, 20703);
    }

    @Test
    void theMonstersKeepSomeKeysForWhoeverFinishedTheFloorBefore() {
        CharacterId hunter = new CharacterId(1);
        List<DropCondition> judges = new ArrayList<>();
        for (int finished : List.of(20531, 20532)) {
            for (TowerDoors state : List.of(opened(1, 2), opened(1, 2, 3))) {
                Map<Integer, List<MonsterLoot.Drop>> drops = new HashMap<>();
                tower.drop(recorded(drops), new PluginSettings(Map.of("key-drop", "25")), player(Set.of(finished), 0), state);
                assertThat(drops.get(159)).singleElement().satisfies(drop -> {
                    assertThat(drop.itemTemplateId()).isEqualTo(20533);
                    assertThat(drop.percent()).isEqualTo(25);
                    judges.add(drop.condition());
                });
            }
        }
        assertThat(judges).extracting(judge -> ((DropCondition.Deserved) judge).judge().test(hunter))
                .containsExactly(false, false, true, false);
    }

    @Test
    void mordGivesTheLastKeyBackToWhoeverAsks() {
        NpcQuestion mord = world.questions.get(205041).get();
        assertThat(mord.answers()).contains(206342);
        assertThat(mord.conditionsOf(206342).expression()).isEqualTo("Qf=20571&PO!20572");
        RecordedWorld over = new RecordedWorld();
        tower.install(over, PluginSettings.EMPTY, NOBODY, opened(42), player -> 0);
        assertThat(over.questions.get(205041).get().answers()).doesNotContain(206342);
    }

    @Test
    void everythingTheTowerPaysOpensTheFourChests() {
        int tokens = steps().flatMap(step -> step.reward().items().stream())
                .filter(item -> item.templateId() == SeasonItems.TEMPOTON).mapToInt(QuestReward.Item::quantity).sum()
                + RelicTrade.read().relics().stream().mapToInt(RelicTrade.Relic::tokens).sum();
        assertThat(PortalChest.readAll()).extracting(PortalChest::tokens).containsExactly(2000, 4000, 6000, 8000)
                .allMatch(needed -> needed <= tokens);
        assertThat(world.questions.get(215002).get().conditionsOf(215032).expression()).isEqualTo("PO=20505,4000");
        assertThat(rewardsOf(world.quests.get(20701))).containsExactly(new QuestReward.Item(20529, 1));
    }

    @Test
    void annabethShowsTheFightOfHerFloor() {
        assertThat(world.answers.get(205812).actions()).isEqualTo(world.answers.get(205606).actions());
    }

    @Test
    void theHallAndTheRoofLeadToTheCurrentChallenge() {
        CharacterId climber = new CharacterId(1);
        MapPosition second = TowerRoom.ofFloor(2).entrance();
        TOLD.clear();
        CurrentChallenge current = new CurrentChallenge(TowerFloor.readAll(), player(Set.of(20531), 0), opened(1, 2));

        assertThat(current.from(TowerRoom.HALL.waysDown()).walked(climber, List.of(351, 336))).contains(second);
        assertThat(current.from(List.of(TowerRoom.HATCH)).walked(climber, List.of(205))).contains(second);
        assertThat(TOLD).hasSize(2).allMatch(text -> text.contains("ton défi actuel"));
        assertThat(current.from(List.of(TowerRoom.HATCH)).walked(climber, List.of(205, 192))).as("walked past").isEmpty();
        assertThat(new CurrentChallenge(TowerFloor.readAll(), player(Set.of(20531), 0), opened(1)).of(climber))
                .as("the second is still locked").map(TowerFloor::number).contains(1);
        assertThat(new CurrentChallenge(TowerFloor.readAll(), player(Set.of(), 0), opened()).of(climber)).isEmpty();
    }

    @Test
    void botsOnlyFightOnTheFloorsPlayersOpened() {
        assertThat(world.bots.openFloors()).as("no key handed in yet").isEmpty();
        ClimbingBots climbers = new ClimbingBots(TowerFloor.readAll(), player(Set.of(20531, 20533), 0),
                opened(IntStream.rangeClosed(1, 8).toArray()));
        assertThat(climbers.openFloors()).extracting(BotTower.Floor::number).as("neither collections, puzzles nor Symmetron")
                .containsExactly(1, 2, 5, 6, 8);
        assertThat(climbers.openFloors()).filteredOn(BotTower.Floor::isPlayedAlone).extracting(BotTower.Floor::number)
                .containsExactly(1);
        assertThat(climbers.beatenBy(new CharacterId(CharacterId.FIRST_BOT))).containsExactly(1);
        assertThat(climbers.holds(climbers.openFloors().get(1).entrance().mapId())).isTrue();
        assertThat(climbers.holds(ChallengeTower.ENTRANCE.mapId())).isTrue();
        assertThat(climbers.holds(7411)).isFalse();
    }

    @Test
    void theLastFloorIsTheFightAgainstBehef() {
        ArrangedFight last = fightOf(42);
        assertThat(world.quests.get(20572).firstStep().objectives()).singleElement().satisfies(objective -> {
            assertThat(objective.type()).isEqualTo(ObjectiveType.DEFEAT_IN_ONE_FIGHT);
            assertThat(last.monsters()).singleElement()
                    .satisfies(boss -> assertThat(boss.monsterId()).isEqualTo(objective.monsterId()));
        });
    }

    @Test
    void aMonsterOfTheDepthsFightsTheHeroes() {
        AnswerAction.StartFight story = (AnswerAction.StartFight) world.answers.get(205636).actions().getLast();

        assertThat(story.fight().monsters()).extracting(SummonedMonster::monsterId)
                .containsExactly(20438, 20481, 20483, 20484);
        assertThat(story.fight().allies()).containsExactly(new SummonedMonster(2801, 5));
        assertThat(story.fight().scene()).hasValueSatisfying(scene -> {
            assertThat(scene.role()).isEqualTo(new SummonedMonster(2800, 5));
            assertThat(world.maps).containsKey(scene.place().mapId());
        });
    }

    @Test
    void lazarusFindsAMummyInTheLabyrinth() {
        AnswerAction.StartFight memory = (AnswerAction.StartFight) world.answers.get(205621).actions().getLast();

        assertThat(memory.fight().allies()).hasSize(3);
        assertThat(memory.fight().scene()).hasValueSatisfying(scene -> {
            assertThat(scene.place().mapId()).isEqualTo(9881);
            assertThat(scene.places()).as("this map has no start cells").isPresent();
        });
    }

    @Test
    void aSmallServerMayLowerTheLifeOfTheBosses() {
        assertThat(lifeOfTheDoor(Map.of())).isEqualTo(200_000);
        assertThat(lifeOfTheDoor(Map.of("tower-life", "40"))).isEqualTo(80_000);
        assertThat(lifeOfTheDoor(Map.of("tower-life", "0"))).isEqualTo(1);
    }

    private static int lifeOfTheDoor(Map<String, String> settings) {
        return TowerBosses.read(new PluginSettings(settings)).entrySet().stream()
                .filter(boss -> boss.getKey().name().equals("Mordsdoor")).findFirst().orElseThrow()
                .getValue().getFirst().life();
    }

    @Test
    void theRoomOfLettersIsPlayedOnFoot() {
        assertThat(world.answers).doesNotContainKey(205622);
        assertThat(world.questions.get(205422).get().answers()).containsExactly(205165);
    }

    @Test
    void theBossesHaveTheirOwnNameAndOneGrade() {
        assertThat(TowerBosses.read()).hasSize(68);
        TowerBosses.read().keySet().stream().filter(boss -> boss.name().equals("Barrière")).forEach(barrier ->
                assertThat(barrier.gfxId()).isBetween(9340, 9343));
        assertThat(TowerBosses.read()).allSatisfy((boss, grades) -> {
            if (boss.name().equals("Barrière") || boss.id() == Symmetron.MONSTER || boss.id() == Behef.PORTAL) {
                return;
            }
            assertThat(grades).singleElement().satisfies(grade -> assertThat(grade.spells()).isNotEmpty());
            assertThat(fights().flatMap(ChallengeTowerTest::peopleOf))
                    .anyMatch(champion -> champion.monsterId() == boss.id() && champion.grade() == 1);
        });
        assertThat(TowerBosses.texts()).contains("n: \"Bouftoufou\"").contains("n: \"Bull Angry\"")
                .contains("n: \"Intimimicro\"").contains("n: \"Intimimicrok\"");
    }

    private static Stream<SummonedMonster> peopleOf(ArrangedFight fight) {
        return Stream.of(fight.monsters(), fight.allies(), fight.scene().map(ArrangedFight.Scene::role).stream().toList())
                .flatMap(List::stream);
    }

    @Test
    void theMemoriesArePlayedElsewhereAsAHeroAndLeadBack() {
        AnswerAction.StartFight first = (AnswerAction.StartFight) world.answers.get(205601).actions().getLast();
        assertThat(first.fight().rewarded()).isFalse();
        assertThat(first.fight().allies()).extracting(SummonedMonster::monsterId).containsExactly(20482, 20483, 20484);
        assertThat(first.fight().scene()).hasValueSatisfying(scene -> {
            assertThat(scene.place().mapId()).isEqualTo(10277);
            assertThat(scene.role().monsterId()).isEqualTo(20481);
            assertThat(scene.back()).isEqualTo(TowerRoom.ofFloor(1).entrance());
        });
        assertThat(fightOf(2).scene()).isEmpty();
        AnswerAction.StartFight duel = (AnswerAction.StartFight) world.answers.get(205614).actions().getLast();
        assertThat(duel.fight().allies()).isEmpty();
        assertThat(duel.fight().scene()).hasValueSatisfying(scene -> {
            assertThat(scene.place()).isEqualTo(new MapPosition(TowerRoom.ofFloor(14).mapId(), 197));
            assertThat(scene.places()).contains(new FightPlaces(List.of(197), List.of(281)));
        });
    }

    @Test
    void aChestOpensOnceForWhoeverWonItsFloor() {
        assertThat(world.questions.get(215102).get().redirects())
                .extracting(redirect -> redirect.conditions().expression(), NpcQuestion.Redirect::questionId)
                .containsExactly(tuple("Qf=20652", 215251), tuple("Qf=20532", 215152));
        assertThat(world.answers.get(215202).actions()).containsExactly(new AnswerAction.StartQuest(20652),
                new AnswerAction.CompleteObjective(215352), new AnswerAction.AskQuestion(215250));
    }

    @Test
    void aFloorWonShowsItsChestAndFreesItsDragon() {
        CagedDragon mikhal = CagedDragon.readAll().get(1);
        assertThat(mikhal.name()).isEqualTo("Mikhal");
        RecordedWorld won = new RecordedWorld();
        mikhal.install(won, player(Set.of(TowerFloor.idOf(25)), TowerFloor.idOf(26)));
        CharacterId someone = new CharacterId(1);

        assertThat(won.veils.get(mikhal.id()).hidesFrom(someone)).isTrue();
        assertThat(world.veils.get(mikhal.id()).hidesFrom(someone)).isFalse();
        assertThat(world.veils.get(20752).hidesFrom(someone)).isTrue();
    }

    @Test
    void theOfficialMonstersKeepTheirResistancesAndColors() {
        Map<String, Resistances> resistances = new HashMap<>();
        TowerBosses.read().forEach((boss, grades) -> resistances.put(boss.name(), grades.getFirst().resistances()));

        assertThat(resistances).containsEntry("Parchomancien Ignis", new Resistances(35, 20, 90, -10, 20, 245, 225))
                .containsEntry("Jiva la Sage", new Resistances(35, 35, 35, 45, 35, 150, 150))
                .containsEntry("Bouftoufou", Resistances.NONE);
        assertThat(TowerBosses.read().keySet()).filteredOn(boss -> boss.name().startsWith("Parchomancien"))
                .extracting(MonsterTemplate::colors).hasSize(4).doesNotHaveDuplicates();
    }

    @Test
    void eachSeasonHasTheThreeGuardiansOfItsMonths() {
        Map<Integer, Integer> levels = new HashMap<>();
        TowerBosses.read().keySet().forEach(boss -> levels.put(boss.id(), boss.levels().getFirst()));

        Map.of(24, 130, 29, 150, 33, 170, 38, 180).forEach((floor, level) -> assertThat(
                fights().map(fight -> fight.monsters().stream()
                        .map(champion -> levels.getOrDefault(champion.monsterId(), 0)).toList()))
                .as("floor " + floor).contains(List.of(level, level, level)));
    }

    @Test
    void aTrialMustBeWinnable() {
        assertThatThrownBy(() -> new FloorTrial.Fight(List.of(), Optional.empty(), OptionalInt.empty()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void theKeyOfSydreIsKeptAndLeadsToTheHall() {
        assertThat(world.uses.get(20506)).containsExactly(new UseAction.Teleport(ChallengeTower.ENTRANCE.mapId(),
                ChallengeTower.ENTRANCE.cellId(), true));
        assertThat(tower.texts("items")).contains("I.u[20506] = {n: \"Clé de Sydre\"").contains("u: true");
        assertThat(world.uses.get(20531)).isEmpty();
    }

    @Test
    void everyScrollIsWorthParchotonsByItsRarity() {
        List<NpcBarter> barters = world.barters.get(RECYCLER);

        assertThat(barters).hasSize(83).contains(new NpcBarter(PARCHOTON, 1, Map.of(20600, 1)))
                .allSatisfy(barter -> assertThat(barter.itemTemplateId()).isEqualTo(PARCHOTON));
        assertThat(barters).filteredOn(barter -> barter.quantity() == 30).hasSize(5);
        assertThat(barters).extracting(NpcBarter::cost).doesNotHaveDuplicates();
    }

    @Test
    void theServerChoosesWhatAParchotonIsWorth() {
        RecordedWorld cheap = new RecordedWorld();
        tower.install(cheap, new PluginSettings(Map.of("recycle-common", "0", "recycle-legendary", "50",
                "price-emerald", "12")), NOBODY, doors, player -> 0);

        assertThat(cheap.barters.get(RECYCLER)).as("nobody takes the common ones").hasSizeLessThan(83)
                .noneMatch(barter -> barter.quantity() == 1).anyMatch(barter -> barter.quantity() == 50);
        assertThat(cheap.tokenSales.get(MERCHANT)).contains(new NpcTokenSale(20521, PARCHOTON, 12,
                ItemConditions.parse("Qf=20550")));
    }

    /** Ce que les vidéos montrent aux étals de Cléo Melette et d'Olli Van Deurh. */
    @Test
    void theMerchantsSellForParchotons() {
        assertThat(world.tokenSales.get(MERCHANT)).extracting(NpcTokenSale::itemTemplateId, NpcTokenSale::price)
                .containsExactly(tuple(20521, 300), tuple(20522, 400), tuple(20523, 400), tuple(20524, 800), tuple(20573, 800),
                        tuple(20574, 800), tuple(20575, 1000))
                .allSatisfy(sale -> assertThat(world.items.get((Integer) sale.toList().getFirst()).effects())
                        .as("bound").contains(new ItemEffect(3040, 0, 0, "")));
        assertThat(world.tokenSales.get(20510)).extracting(NpcTokenSale::price).hasSize(12).containsOnly(4, 8);
        assertThat(world.tokenSales.keySet()).allSatisfy(npc -> assertThat(tower.texts("npc"))
                .containsPattern("N\\.d\\[" + npc + "] = \\{n: \"[^\"]+\", a: \\[1, 3]}"));
    }

    private PluginMonsters recorded(Map<Integer, List<MonsterLoot.Drop>> drops) {
        return new PluginMonsters() {
            @Override
            public void add(MonsterTemplate monster, List<MonsterGradeStats> grades) {
                throw new AssertionError("unexpected " + monster);
            }

            @Override
            public void place(MapPosition position, ArrangedFight fight) {
                assertThat(world.maps).containsKey(position.mapId());
                assertThat(fight.scene()).isEmpty();
                assertThat(fight.rewarded()).isFalse();
            }

            @Override
            public void script(int monsterId, MonsterScript script) {
                throw new UnsupportedOperationException();
            }

            @Override
            public void addDrop(int monsterId, MonsterLoot.Drop drop) {
                drops.computeIfAbsent(monsterId, id -> new ArrayList<>()).add(drop);
            }

            @Override
            public void removeDrops(Collection<Integer> itemTemplateIds) {
                throw new UnsupportedOperationException();
            }

            @Override
            public void addDropToAll(MonsterLoot.Drop drop) {
                assertThat(drop.itemTemplateId()).as("the biscuit").isEqualTo(20513);
            }
        };
    }

    @Test
    void eachBossKeepsItsDofus() {
        Map<Integer, List<MonsterLoot.Drop>> drops = new HashMap<>();
        TowerBosses.drop(recorded(drops), new PluginSettings(Map.of("tower-dofus-drop", "40")));

        assertThat(drops.get(20451)).extracting(MonsterLoot.Drop::itemTemplateId).containsExactly(20508, 20510);
        assertThat(drops.values()).flatExtracting(found -> found).hasSize(9).allSatisfy(drop -> {
            assertThat(drop.percent()).isEqualTo(40);
            assertThat(drop.condition()).isEqualTo(new DropCondition.FirstCopy());
            ItemTemplate dofus = world.items.get(drop.itemTemplateId());
            assertThat(dofus.superType()).isEqualTo(ItemSuperType.DOFUS);
            assertThat(dofus.effects()).isNotEmpty().allSatisfy(effect ->
                    assertThat(StatEffect.fromEffectId(effect.effectId())).isPresent());
        });
        assertThat(world.items.get(7043).effects()).hasSize(10).contains(new ItemEffect(214, 1, 10, ""));
    }

    @Test
    void ellieNyageOffersOneParchouetteThenSellsWhatItEats() {
        ItemTemplate pet = world.items.get(Parchouette.ITEM);
        PetDiet diet = pet.diet().orElseThrow();
        assertThat(pet.effects()).containsExactly(ItemEffect.fixed(111, 1));
        assertThat(diet.mealTimes()).as("never hungry").isEmpty();
        assertThat(diet.foods()).hasSize(6).allSatisfy(food -> {
            assertThat(world.items).containsKey(food.foodId());
            assertThat(world.tokenSales.get(20509)).anyMatch(sale -> sale.itemTemplateId() == food.foodId());
        });
        assertThat(rewardsOf(world.quests.get(Parchouette.QUEST)))
                .containsExactly(new QuestReward.Item(Parchouette.ITEM, 1));
        assertThat(world.questions.get(205091).get().redirects()).as("only one is offered").singleElement()
                .satisfies(redirect -> assertThat(redirect.questionId()).isEqualTo(205092));
    }

    @Test
    void everyFloorGivesTempotonsAndParchotons() {
        assertThat(world.quests.values()).filteredOn(quest -> quest.id() > 20530 && quest.id() < 20600).hasSize(LAST_FLOOR)
                .allSatisfy(quest -> assertThat(rewardsOf(quest)).extracting(QuestReward.Item::templateId)
                        .contains(20505, 20504));
    }

    @Test
    void theClientHasATextForEverythingAndNoneIsTakenFromTheGame() throws IOException {
        assertNamed("npc", "N.d", world.npcs.keySet());
        assertNamed("dialog", "D.q", world.questions.keySet());
        assertNamed("dialog", "D.a", world.answers.keySet());
        assertNamed("quests", "Q.q", world.quests.keySet());
        assertNamed("quests", "Q.s", Set.copyOf(steps().map(QuestStep::id)
                .toList()));
        assertNamed("quests", "Q.o", Set.copyOf(steps()
                .flatMap(step -> step.objectives().stream()).map(objective -> objective.id()).toList()));
        assertNamed("items", "I.u", Set.copyOf(world.items.keySet().stream()
                .filter(item -> !REDEFINED.contains(item)).toList()));
        assertThat(tower.texts("spells")).isEmpty();
    }

    private void assertNamed(String file, String table, Set<Integer> expected) throws IOException {
        String classic = Files.readString(Path.of("..", "lang", "text", file + "_fr.txt"));
        Matcher entry = Pattern.compile("(?m)^" + Pattern.quote(table) + "\\[(\\d+)] = .*;$").matcher(tower.texts(file));
        List<Integer> named = new ArrayList<>();
        while (entry.find()) {
            named.add(Integer.valueOf(entry.group(1)));
        }
        assertThat(named).as(table).containsExactlyInAnyOrderElementsOf(expected)
                .allSatisfy(id -> assertThat(id.equals(Parchouette.ITEM) ? "" : classic)
                        .doesNotContain("\n" + table + "[" + id + "] ="));
    }

    private Stream<QuestStep> steps() {
        return world.quests.values().stream().flatMap(quest -> quest.steps().stream());
    }

    private static List<QuestReward.Item> rewardsOf(Quest quest) {
        return quest.firstStep().reward().items();
    }

    /** Les combats des étages, lancés par un habitant ou par les champions de la salle. */
    private static Stream<ArrangedFight> fights() {
        return TowerFloor.readAll().stream().filter(floor -> floor.trial() instanceof FloorTrial.Fight)
                .map(floor -> fightOf(floor.number()));
    }

    private static ArrangedFight fightOf(int floor) {
        return ((FloorTrial.Fight) TowerFloor.readAll().get(floor - 1).trial()).fight(floor);
    }

    @Test
    void whoEntersTheRoomOfItsChampionsTakesUpTheChallenge() {
        List<Integer> started = new ArrayList<>();
        PluginPlayers players = (PluginPlayers) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] {PluginPlayers.class}, (proxy, method, arguments) -> {
                    assertThat(method.getName()).isEqualTo("startQuest");
                    started.add((Integer) arguments[1]);
                    return null;
                });
        for (int map : List.of(20501, 20502, 20503, 20542, 7411)) {
            tower.entered(players, new CharacterId(1), map);
        }
        assertThat(started).containsExactly(20532, 20572);
    }

    private <A extends AnswerAction> Stream<A> actions(Class<A> type) {
        return world.answers.values().stream().flatMap(answer -> answer.actions().stream())
                .filter(type::isInstance).map(type::cast);
    }

    /** Seulement ce que la saison partage entre tous. */
    private static final class InMemoryStorage implements PluginStorage {

        private final Map<String, String> shared = new HashMap<>();

        @Override
        public Map<String, String> of(CharacterId character) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void put(CharacterId character, String name, String value) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void remove(CharacterId character, String name) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Map<String, String> shared() {
            return Map.copyOf(shared);
        }

        @Override
        public void share(String name, String value) {
            shared.put(name, value);
        }
    }

    /** Le monde vu d'un plugin : retient ce qu'il y ajoute. */
    private static final class RecordedWorld implements PluginWorld {

        private BotTower bots;

        @Override
        public void openToBots(BotTower tower) {
            assertThat(bots).isNull();
            bots = tower;
        }

        private final Map<Integer, ItemTemplate> items = new HashMap<>();
        private final Map<Integer, List<UseAction>> uses = new HashMap<>();
        private final Map<Integer, UseRule> rules = new HashMap<>();
        private final Map<Integer, NpcTemplate> npcs = new HashMap<>();
        private final List<NpcSpawn> spawns = new ArrayList<>();
        private final Map<Integer, List<NpcBarter>> barters = new HashMap<>();
        private final Map<Integer, List<NpcTokenSale>> tokenSales = new HashMap<>();
        private final Map<Integer, Supplier<NpcQuestion>> questions = new HashMap<>();
        private final Map<Integer, NpcAnswer> answers = new HashMap<>();
        private final Map<Integer, Quest> quests = new HashMap<>();
        private final List<Teleporter> exits = new ArrayList<>();
        private final Map<MapPosition, ExitGuard> guards = new HashMap<>();
        private final Map<Integer, AddedMap> maps = new HashMap<>();
        private final Map<Integer, StepWatcher> watchers = new HashMap<>();
        private final Map<Integer, NpcVeil> veils = new HashMap<>();
        private final Map<MapPosition, TouchWatcher> touches = new HashMap<>();

        @Override
        public void addItem(ItemTemplate item, List<UseAction> useActions) {
            assertThat(items.put(item.id(), item)).isNull();
            uses.put(item.id(), useActions);
        }

        @Override
        public void addWorth(int itemId, long kamas) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void addUseRule(int itemId, UseRule rule) {
            assertThat(rules.put(itemId, rule)).isNull();
        }

        @Override
        public void addNpc(NpcTemplate npc) {
            assertThat(npcs.put(npc.id(), npc)).isNull();
        }

        @Override
        public void removeNpc(MapPosition position) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void placeNpc(NpcSpawn spawn) {
            spawns.add(spawn);
        }

        @Override
        public void addBarters(int npcTemplateId, List<NpcBarter> added) {
            assertThat(barters.put(npcTemplateId, added)).isNull();
        }

        @Override
        public void addTokenSales(int npcTemplateId, List<NpcTokenSale> sales) {
            assertThat(tokenSales.put(npcTemplateId, sales)).isNull();
        }

        @Override
        public void addQuestion(NpcQuestion question) {
            addQuestion(question.id(), () -> question);
        }

        @Override
        public void addQuestion(int id, Supplier<NpcQuestion> question) {
            assertThat(questions.put(id, question)).isNull();
        }

        @Override
        public void addAnswer(NpcAnswer answer) {
            assertThat(answers.put(answer.id(), answer)).isNull();
        }

        @Override
        public void addQuest(Quest quest) {
            assertThat(quests.put(quest.id(), quest)).isNull();
        }

        @Override
        public void addExit(Teleporter exit) {
            exits.add(exit);
        }

        @Override
        public void guardExit(MapPosition location, ExitGuard guard) {
            assertThat(guards.put(location, guard)).isNull();
        }

        @Override
        public void watchSteps(int mapId, StepWatcher watcher) {
            assertThat(watchers.put(mapId, watcher)).isNull();
        }

        @Override
        public void watchTouch(MapPosition object, TouchWatcher watcher) {
            assertThat(touches.put(object, watcher)).isNull();
        }

        @Override
        public void veilNpc(int npcTemplateId, NpcVeil veil) {
            assertThat(veils.put(npcTemplateId, veil)).isNull();
        }

        @Override
        public void addMap(AddedMap map) {
            assertThat(maps.put(map.id(), map)).isNull();
        }
    }
}
