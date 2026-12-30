package fr.emu129.application.service.game;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.InMemoryItemTemplates;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryNpcRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemoryTeleporters;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.NpcRepository;
import fr.emu129.application.port.out.QuestRepository;
import fr.emu129.application.port.out.TeleporterRepository;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.fight.AddedMap;
import fr.emu129.domain.fight.FightPlaces;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.UseAction;
import fr.emu129.domain.item.UseRule;
import fr.emu129.domain.npc.AnswerAction;
import fr.emu129.domain.npc.NpcAnswer;
import fr.emu129.domain.npc.NpcBarter;
import fr.emu129.domain.npc.NpcQuestion;
import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.npc.NpcTemplate;
import fr.emu129.domain.npc.NpcTokenSale;
import fr.emu129.domain.quest.Quest;
import fr.emu129.domain.quest.QuestObjective;
import fr.emu129.domain.quest.QuestReward;
import fr.emu129.domain.quest.QuestStep;
import fr.emu129.domain.scene.Teleporter;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCapabilities;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPlace;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;

/** Ce qu'un module ajoute au monde se trouve comme le reste, et le monde garde ce qu'il a. */
class ExtensionWorldTest {

    private static final int MAP = 7411;
    private static final int KEY = 20531;
    private static final ItemTemplate WORLD_ITEM = new ItemTemplate(468, "Pain", 33, ItemSuperType.CONSUMABLE, 1, 1, 1,
            List.of());
    private static final ItemTemplate ADDED_ITEM = new ItemTemplate(KEY, "Clé", 84, ItemSuperType.RESOURCE, 1, 1, 0,
            List.of());

    private final ExtensionWorld extensions = new ExtensionWorld();

    @Test
    void itemsOfTheWorldAndOfTheModuleAreFoundTogether() {
        UseAction travel = new UseAction.Teleport(MAP, 311, true);
        ItemTemplateRepository items = extensions.over(new InMemoryItemTemplates().save(WORLD_ITEM).cosmetics(468)
                .targetables(468).useActions(468, new UseAction.RestoreLife(1, 1)).sell(9, WORLD_ITEM));
        assertThat(items.findById(KEY)).isEmpty();
        extensions.addItem(ADDED_ITEM, List.of(travel));

        assertThat(items.findById(KEY)).contains(ADDED_ITEM);
        assertThat(items.findById(468)).contains(WORLD_ITEM);
        assertThat(items.findByIds(List.of(KEY, 468, 1))).isEqualTo(Map.of(KEY, ADDED_ITEM, 468, WORLD_ITEM));
        assertThat(items.findUseActions(KEY)).containsExactly(travel);
        UseRule rule = new UseRule(Set.of(MAP), "Pas ici.", "");
        extensions.addUseRule(KEY, rule);
        assertThat(items.findUseRule(KEY)).contains(rule);
        assertThat(items.findUseRule(468)).isEmpty();
        assertThat(items.findUseActions(468)).containsExactly(new UseAction.RestoreLife(1, 1));
        assertThat(items.findSoldBy(9)).containsExactly(WORLD_ITEM);
        NpcTokenSale sale = new NpcTokenSale(KEY, 468, 3);
        assertThat(items.findTokenSalesOf(9)).isEmpty();
        extensions.addTokenSales(9, List.of(sale));
        assertThat(items.findTokenSalesOf(9)).containsExactly(sale);
        assertThat(items.isCosmetic(468)).isTrue();
        assertThat(items.isCosmetic(KEY)).isFalse();
        assertThat(items.isTargetable(468)).isTrue();
        assertThat(items.isTargetable(KEY)).isFalse();
        assertThat(items.findSet(1)).isEmpty();
        assertThat(items.findSetsNamed("x")).isEmpty();
        assertThat(items.findSetsContaining(468)).isEmpty();
        assertThat(items.findBartersOf(9)).isEmpty();
        NpcBarter one = new NpcBarter(1, 1, Map.of(2, 3));
        NpcBarter other = new NpcBarter(4, 1, Map.of(5, 6));
        extensions.addBarters(9, List.of(one));
        extensions.addBarters(9, List.of(other));
        assertThat(items.findBartersOf(9)).containsExactly(one, other);
    }

    @Test
    void aCosmeticItemOfTheGameCanBecomeARealOne() {
        ItemTemplateRepository items = extensions.over(new InMemoryItemTemplates().save(WORLD_ITEM)
                .cosmetics(WORLD_ITEM.id(), KEY));
        extensions.addItem(ADDED_ITEM, List.of());

        assertThat(items.isCosmetic(WORLD_ITEM.id())).isTrue();
        assertThat(items.isCosmetic(KEY)).as("the module says what it does").isFalse();
    }

    @Test
    void npcsOfTheModuleStandNextToThoseOfTheWorld() {
        InMemoryNpcRepository world = new InMemoryNpcRepository();
        NpcSpawn banker = new NpcSpawn(100, new MapPosition(MAP, 200), Orientation.DEFAULT);
        world.placeNpc(banker);
        NpcRepository npcs = extensions.over(world);
        NpcTemplate lazarus = new NpcTemplate(20500, "Lazarus", 9066, 100, 100, 0, -1, -1, -1, "", -1, 0, 205001);
        NpcSpawn here = new NpcSpawn(20500, new MapPosition(MAP, 311), Orientation.DEFAULT);
        NpcSpawn elsewhere = new NpcSpawn(20500, new MapPosition(1, 311), Orientation.DEFAULT);
        NpcQuestion question = new NpcQuestion(205001, List.of(), List.of(205101));
        NpcAnswer answer = new NpcAnswer(205101, List.of(new AnswerAction.EndDialog()));
        extensions.addNpc(lazarus);
        extensions.placeNpc(here);
        extensions.placeNpc(elsewhere);
        extensions.addQuestion(question);
        extensions.addAnswer(answer);

        assertThat(npcs.findSpawnsOn(MAP)).containsExactly(banker, here);
        assertThat(npcs.countSpawns()).isEqualTo(world.countSpawns() + 2);
        assertThat(npcs.findTemplates(List.of(20500))).containsExactly(Map.entry(20500, lazarus));
        assertThat(npcs.findQuestion(205001)).contains(question);
        assertThat(npcs.findQuestion(1)).isEqualTo(world.findQuestion(1));
        assertThat(npcs.findAnswer(205101)).contains(answer);
        assertThat(npcs.findAnswer(1)).isEqualTo(world.findAnswer(1));
        assertThat(npcs.findGreetingOn(MAP, 100)).isEqualTo(OptionalInt.empty());
        assertThat(npcs.findCurrency(100)).isEqualTo(OptionalInt.empty());
        assertThat(npcs.findPassages(MAP, 1)).isEmpty();
    }

    @Test
    void anNpcRemovedByTheModuleKeepsItsOtherPlaces() {
        InMemoryNpcRepository world = new InMemoryNpcRepository();
        NpcSpawn gone = new NpcSpawn(809, new MapPosition(MAP, 241), Orientation.DEFAULT);
        NpcSpawn neighbour = new NpcSpawn(2012, new MapPosition(MAP, 209), Orientation.DEFAULT);
        NpcSpawn elsewhere = new NpcSpawn(809, new MapPosition(705, 241), Orientation.DEFAULT);
        List.of(gone, neighbour, elsewhere).forEach(world::placeNpc);
        NpcRepository npcs = extensions.over(world);
        extensions.removeNpc(gone.position());

        assertThat(npcs.findSpawnsOn(MAP)).containsExactly(neighbour);
        assertThat(npcs.findSpawnsOn(705)).containsExactly(elsewhere);
        assertThat(npcs.countSpawns()).isEqualTo(world.countSpawns() - 1);
    }

    @Test
    void theConsoleStillPlacesAndRemovesNpcsOfTheWorld() {
        InMemoryNpcRepository world = new InMemoryNpcRepository();
        NpcRepository npcs = extensions.over(world);
        MapPosition place = new MapPosition(MAP, 200);
        npcs.placeNpc(new NpcSpawn(100, place, Orientation.DEFAULT));
        assertThat(world.findSpawnsOn(MAP)).hasSize(1);

        assertThat(npcs.removeNpc(place)).isTrue();
        assertThat(world.findSpawnsOn(MAP)).isEmpty();
    }

    @Test
    void questsOfTheModuleAreFoundByTheirPartsToo() {
        QuestRepository quests = extensions.over(QuestRepository.NONE);
        Quest quest = new Quest(20501, List.of(new QuestStep(205001,
                List.of(QuestObjective.talkTo(205002, 20504), QuestObjective.talkTo(205003, 20505)), QuestReward.NONE)));
        extensions.addQuest(quest);
        extensions.addAnswer(new NpcAnswer(1, List.of(new AnswerAction.CompleteObjective(205003))));

        assertThat(quests.findQuest(20501)).contains(quest);
        assertThat(quests.findQuest(1)).isEmpty();
        assertThat(quests.findQuestOfObjective(205002)).contains(quest);
        assertThat(quests.findQuestOfObjective(1)).isEmpty();
        assertThat(quests.findQuestIdOfStep(205001)).contains(20501);
        assertThat(quests.findQuestIdOfStep(1)).isEmpty();
        assertThat(quests.completedByDialog(205002)).isFalse();
        assertThat(quests.completedByDialog(205003)).isTrue();
        assertThat(quests.findGreetings(20504)).isEmpty();
        assertThat(quests.findCityQuests()).isEmpty();
        assertThat(quests.findOrderQuests()).isEmpty();
    }

    @Test
    void anExitOfTheModuleTakesThePlaceOfThatOfTheWorld() {
        InMemoryTeleporters world = new InMemoryTeleporters();
        MapPosition shared = new MapPosition(MAP, 10);
        Teleporter kept = new Teleporter(new MapPosition(MAP, 20), new MapPosition(1, 1));
        TeleporterRepository exits = extensions.over(world);
        exits.save(new Teleporter(shared, new MapPosition(2, 2)));
        exits.save(kept);
        Teleporter added = new Teleporter(shared, new MapPosition(3, 3));
        Teleporter elsewhere = new Teleporter(new MapPosition(1, 10), new MapPosition(3, 3));
        extensions.addExit(added);
        extensions.addExit(elsewhere);

        assertThat(exits.findAt(shared)).contains(added);
        assertThat(exits.findAt(kept.location())).contains(kept);
        assertThat(exits.findOnMap(MAP)).containsExactlyInAnyOrder(kept, added);
        assertThat(exits.count()).isEqualTo(world.count() + 2);
        exits.remove(kept.location());
        assertThat(world.findAt(kept.location())).isEmpty();
    }

    @Test
    void onlyThoseTheGuardLetsThroughPassAnExit() {
        MapPosition stairs = new MapPosition(MAP, 10);
        extensions.guardExit(stairs, player -> player.value() == 1 ? Optional.empty() : Optional.of("closed"));
        GuardedExits guarded = new GuardedExits(extensions, new InMemoryPresence());

        assertThat(guarded.mayPass(new CharacterId(1), stairs, new MapPosition(1, 1))).isTrue();
        assertThat(guarded.mayPass(new CharacterId(2), stairs, new MapPosition(1, 1))).isFalse();
        assertThat(guarded.mayPass(new CharacterId(2), new MapPosition(MAP, 11), new MapPosition(1, 1))).isTrue();
    }

    @Test
    void anNpcIsHiddenFromThoseItsVeilNames() {
        extensions.veilNpc(20500, player -> player.value() == 1);

        assertThat(extensions.hidesNpc(20500, new CharacterId(1))).isTrue();
        assertThat(extensions.hidesNpc(20500, new CharacterId(2))).isFalse();
        assertThat(extensions.hidesNpc(20501, new CharacterId(1))).isFalse();
    }

    @Test
    void aMapOfTheModuleTakesThePlaceOfThatOfTheWorld() {
        GameMap lake = new GameMap(3573, "0706131721", "6a", 15, 17, new MapCoordinates(-6, -40, 38), "");
        GameMap redrawn = new GameMap(3573, "2612290000", "", 15, 17, new MapCoordinates(-6, -40, 38), "");
        GameMap neighbour = new GameMap(6249, "0706131721", "6a", 15, 17, new MapCoordinates(-6, -40, 38), "");
        FightPlaces places = new FightPlaces(List.of(329), List.of(314));
        InMemoryMapRepository world = new InMemoryMapRepository();
        world.saveAll(List.of(lake, neighbour));
        MapRepository maps = extensions.over(world);
        extensions.addMap(new AddedMap(new MapPlace(redrawn, "Plaine", "Cania", "Continent"), 8,
                new MapCapabilities(3), Optional.of(places)));

        assertThat(maps.findById(3573)).contains(redrawn);
        assertThat(maps.findById(6249)).contains(neighbour);
        assertThat(maps.findByCoordinates(-6, -40)).containsExactlyInAnyOrder(redrawn, neighbour);
        assertThat(maps.findPlace(3573).orElseThrow().map()).isEqualTo(redrawn);
        assertThat(maps.findPlacesAt(-6, -40)).extracting(MapPlace::map).contains(redrawn).doesNotContain(lake);
        assertThat(maps.findAreaId(3573)).hasValue(8);
        assertThat(maps.findFightPlaces(3573)).contains(places);
        assertThat(maps.findCapabilities(3573)).isEqualTo(new MapCapabilities(3));
        assertThat(maps.findAll()).contains(lake).doesNotContain(redrawn);
    }

    @Test
    void twoModulesCannotTakeTheSameNumber() {
        extensions.addItem(ADDED_ITEM, List.of());
        assertThatIllegalArgumentException().isThrownBy(() -> extensions.addItem(ADDED_ITEM, List.of()))
                .withMessage("Item 20531 is already added");
    }
}
