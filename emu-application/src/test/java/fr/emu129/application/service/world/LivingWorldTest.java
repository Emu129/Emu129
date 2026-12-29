package fr.emu129.application.service.world;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedBreeds;
import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryBankRepository;
import fr.emu129.application.fake.InMemoryCharacterQuestRepository;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryEmoteRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryItemTemplates;
import fr.emu129.application.fake.InMemoryKnownZaapRepository;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryMonsterRepository;
import fr.emu129.application.fake.InMemoryNpcRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemorySpellbookRepository;
import fr.emu129.application.fake.InMemoryTeleporters;
import fr.emu129.application.fake.InMemoryZaapRepository;
import fr.emu129.application.fake.InMemoryZaapiRepository;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.npc.DialogStep;
import fr.emu129.application.port.in.world.UseZaapUseCase;
import fr.emu129.application.port.in.world.UseZaapiUseCase;
import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.ItemNotification;
import fr.emu129.application.port.out.KnownZaapRepository;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.PartyNotification;
import fr.emu129.application.service.character.AfterlifeService;
import fr.emu129.application.service.character.Allegiances;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.character.SavePoints;
import fr.emu129.application.service.character.Spellbooks;
import fr.emu129.application.service.game.DescribeMapService;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.game.TeleportService;
import fr.emu129.application.service.inventory.Wearers;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.npc.DialogConditions;
import fr.emu129.application.service.npc.Passages;
import fr.emu129.application.service.npc.TalkToNpcService;
import fr.emu129.application.service.social.KnownEmotes;
import fr.emu129.application.service.vitality.Energies;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.alignment.Alignment;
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
import fr.emu129.domain.item.ItemConditions;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.Keyring;
import fr.emu129.domain.monster.FixedMonsterGroup;
import fr.emu129.domain.monster.MapMonsterRules;
import fr.emu129.domain.monster.MonsterGrade;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.npc.AnswerAction;
import fr.emu129.domain.npc.DialogParameter;
import fr.emu129.domain.npc.DialogPassage;
import fr.emu129.domain.npc.NpcAnswer;
import fr.emu129.domain.npc.NpcQuestion;
import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.npc.NpcTemplate;
import fr.emu129.domain.scene.MapPopulator;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;
import fr.emu129.domain.world.PhoenixStatue;
import fr.emu129.domain.world.Zaap;
import fr.emu129.domain.world.ZaapFares;
import fr.emu129.domain.world.Zaapi;

class LivingWorldTest {

    private static final int ASTRUB = 7411;
    private static final int AMAKNA = 7412;
    private static final int EMPTY = 7413;
    private static final int DUTY_FREE = 10114;
    private static final int KEY = 1568;
    private static final String WALKABLE = "HhGaeaaaaa";

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final TestClock clock = new TestClock();
    private final Lives lives = new Lives(characters, presence, clock);
    private final RecordingEventPublisher events = new RecordingEventPublisher();
    private final InMemoryNpcRepository npcs = new InMemoryNpcRepository();
    private final InMemoryMonsterRepository monsters = new InMemoryMonsterRepository();
    private final InMemoryTeleporters teleporters = new InMemoryTeleporters();
    private final InMemoryZaapRepository zaaps = new InMemoryZaapRepository();
    private final MapPopulations populations = new MapPopulations(npcs, monsters, teleporters,
            new MapPopulator(new SplittableRandom(1)));
    private final InMemoryInventoryRepository inventoryRepository = new InMemoryInventoryRepository();
    private final Inventories inventories = new Inventories(inventoryRepository, characters, presence,
            new FixedExperience(), lives);
    private final EnterGameService enterGame = new EnterGameService(maps, inventories, presence, events,
            characters, new MapPosition(ASTRUB, 311));
    private final DescribeMapService describeMap = new DescribeMapService(presence, maps, populations);
    private final TeleportService teleport = new TeleportService(presence, maps, characters, events);
    private final InMemoryBankRepository banks = new InMemoryBankRepository();
    private final TalkToNpcService talk = new TalkToNpcService(presence, maps, populations, npcs, teleport,
            new Gifts(new InMemoryItemTemplates().save(new ItemTemplate(500, "Pain d'Incarnam", 33,
                    ItemSuperType.FOOD, 1, 1, 10, List.of())), inventories, new SplittableRandom(3)), banks);
    private final InMemoryKnownZaapRepository knownZaaps = new InMemoryKnownZaapRepository();
    private final ZaapDiscoveries zaapDiscoveries = new ZaapDiscoveries(knownZaaps, zaaps, presence, false);
    private String remoteRefusal = "Réservé aux abonnés VIP.";
    private final UseZaapService zaap = new UseZaapService(presence, maps, zaaps, teleport,
            new SavePoints(characters, new MapPosition(ASTRUB, 311)), zaapDiscoveries, inventories,
            new ZaapFares(10), (id, perk) -> Optional.ofNullable(remoteRefusal));
    private final InMemoryZaapiRepository zaapis = new InMemoryZaapiRepository();
    private final UseZaapiService zaapi = new UseZaapiService(presence, zaapis, maps, teleport, inventories);
    private final Energies energies = new Energies(characters, presence);
    private final List<PhoenixStatue> statues = new ArrayList<>();
    private final AfterlifeService afterlife = new AfterlifeService(presence, maps, () -> statues, energies,
            inventories, teleport);
    private final RecordingConnection connection = new RecordingConnection();
    private final PlayerCharacter player;

    LivingWorldTest() {
        maps.saveAll(List.of(map(ASTRUB), map(AMAKNA), map(EMPTY), map(DUTY_FREE)));
        maps.place(DUTY_FREE, "Zone Duty Free", "Duty Free", "Duty Free");
        npcs.saveTemplates(List.of(
                new NpcTemplate(100, "Garde", 9048, 100, 100, 0, -1, -1, -1, "0,0,0,0", -1, 0, 1),
                new NpcTemplate(101, "Garde", 9048, 100, 100, 0, -1, -1, -1, "0,0,0,0", -1, 0, -1),
                new NpcTemplate(102, "Banquier", 9048, 100, 100, 0, -1, -1, -1, "0,0,0,0", -1, 0, 3)));
        npcs.saveSpawns(List.of(new NpcSpawn(100, new MapPosition(ASTRUB, 200), Orientation.SOUTH_WEST),
                new NpcSpawn(101, new MapPosition(ASTRUB, 202), Orientation.SOUTH_WEST),
                new NpcSpawn(102, new MapPosition(ASTRUB, 204), Orientation.SOUTH_WEST)));
        npcs.saveQuestions(List.of(new NpcQuestion(1, List.of(DialogParameter.PLAYER_NAME), List.of(11, 12)),
                new NpcQuestion(2, List.of(), List.of(21, 22, 23)),
                new NpcQuestion(3, List.of(DialogParameter.BANK_COST), List.of(31))));
        npcs.saveAnswers(List.of(
                new NpcAnswer(11, List.of(new AnswerAction.AskQuestion(2))),
                new NpcAnswer(12, List.of(new AnswerAction.EndDialog())),
                new NpcAnswer(21, List.of(new AnswerAction.Teleport(new MapPosition(AMAKNA, 150)))),
                new NpcAnswer(22, List.of()),
                new NpcAnswer(23, List.of(new AnswerAction.GiveItem(500, 2), new AnswerAction.GiveKamas(150),
                        new AnswerAction.EndDialog())),
                new NpcAnswer(31, List.of(new AnswerAction.OpenBank(), new AnswerAction.EndDialog()))));
        monsters.saveMonsters(List.of(new MonsterTemplate(31, "Larve Bleue", 1563, "-1,-1,-1", List.of(2))));
        monsters.saveRules(List.of(new MapMonsterRules(ASTRUB, List.of(new MonsterGrade(31, 2)), 3, 2),
                new MapMonsterRules(EMPTY, List.of(new MonsterGrade(31, 2)), 3, 2)));
        zaaps.saveAll(List.of(new Zaap(new MapPosition(ASTRUB, 268)), new Zaap(new MapPosition(AMAKNA, 300)),
                new Zaap(new MapPosition(DUTY_FREE, 239))));
        player = characters.add(new CharacterDraft(new AccountId(1), new CharacterName("Voyageur"), Breed.IOP,
                Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(ASTRUB, 100)));
        enterGame.enterGame(player, connection);
        describeMap.onMapDescribed(zaapDiscoveries::mapEntered);
        describeMap.describeMapOf(player.id());
        connection.received().clear();
    }

    private static GameMap map(int id) {
        MapCoordinates place = id == AMAKNA ? new MapCoordinates(3, 4, 0) : MapCoordinates.UNKNOWN;
        return new GameMap(id, "v", "", 15, 17, place, WALKABLE.repeat(479));
    }

    @Test
    void groupsWanderOnlyOnMapsWithPlayersAndEveryoneSeesIt() {
        WanderMonstersService wander = new WanderMonstersService(presence, maps, teleporters, populations,
                new SplittableRandom(5), 1);
        List<Integer> before = describeMap.describeMapOf(player.id()).population().monsterGroups().stream()
                .map(group -> group.cellId()).toList();

        int moved = wander.wander();

        assertThat(moved).isPositive();
        assertThat(populations.ifPopulated(EMPTY)).isEmpty();
        assertThat(connection.received()).hasSize(moved)
                .allMatch(MapNotification.MonsterGroupMoving.class::isInstance);
        assertThat(describeMap.describeMapOf(player.id()).population().monsterGroups())
                .extracting(group -> group.cellId())
                .isNotEqualTo(before)
                .doesNotHaveDuplicates()
                .doesNotContain(200, 202);
    }

    @Test
    void aMotionlessGroupNeverLeavesItsCellEvenAfterADefeat() {
        monsters.saveFixedGroups(List.of(new FixedMonsterGroup(new MapPosition(AMAKNA, 279),
                List.of(new FixedMonsterGroup.Member(31, 2, 2)), true)));
        teleport.teleport(player.id(), AMAKNA, OptionalInt.of(150));
        GameMap amakna = maps.findById(AMAKNA).orElseThrow();
        MonsterGroup scarecrow = populations.of(amakna).monsterGroups().getFirst();
        populations.takeGroup(AMAKNA, scarecrow.actorId());
        populations.respawn(amakna, scarecrow);

        int moved = new WanderMonstersService(presence, maps, teleporters, populations, new SplittableRandom(5), 1)
                .wander();

        assertThat(moved).isZero();
        assertThat(populations.of(amakna).monsterGroups()).singleElement()
                .satisfies(group -> assertThat(group.cellId()).isEqualTo(279));
    }

    @Test
    void dialogFollowsTheAnswersUntilATeleport() {
        DialogStep first = talk.startDialog(player.id(), -1);
        assertThat(first).isEqualTo(new DialogStep.Question(-1, 1, List.of("Voyageur"), List.of(11, 12)));

        assertThat(talk.answer(player.id(), 1, 21)).isInstanceOf(DialogStep.Refused.class);
        talk.startDialog(player.id(), -1);
        assertThat(talk.answer(player.id(), 1, 11))
                .isEqualTo(new DialogStep.Question(-1, 2, List.of(), List.of(21, 22, 23)));

        DialogStep last = talk.answer(player.id(), 2, 21);
        assertThat(last).isInstanceOfSatisfying(DialogStep.Teleported.class, teleported ->
                assertThat(teleported.destination().map().id()).isEqualTo(AMAKNA));
        assertThat(presence.find(player.id()).orElseThrow().mapId()).isEqualTo(AMAKNA);
    }

    @Test
    void gatekeeperTakesTheKeyThenTheKeyringAndRefusesEmptyHands() {
        ItemTemplate key = new ItemTemplate(KEY, "Clef", 84, ItemSuperType.QUEST, 1, 1, 100, List.of());
        ItemTemplate keyring = new ItemTemplate(Keyring.TEMPLATE_ID, "Trousseau de clefs", 24, ItemSuperType.QUEST, 1,
                0, 0, List.of(ItemEffect.fixed(Keyring.KEY_EFFECT, KEY)));
        npcs.saveQuestions(List.of(new NpcQuestion(4, List.of(), List.of(12))));
        npcs.saveGreeting(ASTRUB, 101, 4);
        MapPosition room = new MapPosition(AMAKNA, 150);
        npcs.savePassages(ASTRUB, 4, List.of(
                new DialogPassage(41, DialogPassage.Toll.KEY, OptionalInt.of(KEY), List.of(), room),
                new DialogPassage(42, DialogPassage.Toll.KEYRING, OptionalInt.of(KEY), List.of(), room)));
        TalkToNpcService gate = new TalkToNpcService(presence, maps, populations, npcs, teleport,
                new Gifts(new InMemoryItemTemplates(), inventories, new SplittableRandom(3)), banks, Optional.empty(),
                Optional.empty(), Optional.of(new Passages(npcs, inventories, clock)));

        // Muet partout ailleurs, ce PNJ parle ici ; sans clef, il ne propose pas d'entrer.
        assertThat(gate.startDialog(player.id(), -2))
                .isEqualTo(new DialogStep.Question(-2, 4, List.of(), List.of(12)));
        assertThat(gate.answer(player.id(), 4, 41)).isInstanceOf(DialogStep.Refused.class);

        inventories.give(player.id(), key, 1, List.of());
        inventories.give(player.id(), keyring, 1, keyring.effects());
        assertThat(gate.startDialog(player.id(), -2))
                .isEqualTo(new DialogStep.Question(-2, 4, List.of(), List.of(41, 42, 12)));
        assertThat(gate.answer(player.id(), 4, 41)).isInstanceOf(DialogStep.Teleported.class);
        assertThat(inventories.of(player.id()).carried(KEY)).isZero();

        teleport.teleport(player.id(), ASTRUB, OptionalInt.of(100));
        assertThat(gate.startDialog(player.id(), -2))
                .isEqualTo(new DialogStep.Question(-2, 4, List.of(), List.of(42, 12)));
        assertThat(gate.answer(player.id(), 4, 42)).isInstanceOf(DialogStep.Teleported.class);

        teleport.teleport(player.id(), ASTRUB, OptionalInt.of(100));
        assertThat(gate.startDialog(player.id(), -2))
                .isEqualTo(new DialogStep.Question(-2, 4, List.of(), List.of(12)));
    }

    @Test
    void passageItemsAreKeptOrOnlyShown() {
        ItemTemplate relic = new ItemTemplate(901, "Relique", 24, ItemSuperType.QUEST, 1, 1, 0, List.of());
        ItemTemplate brooch = new ItemTemplate(902, "Broche", 24, ItemSuperType.QUEST, 1, 1, 0, List.of());
        Passages passages = new Passages(npcs, inventories, clock);
        DialogPassage passage = new DialogPassage(43, DialogPassage.Toll.FREE, OptionalInt.empty(),
                List.of(new DialogPassage.RequiredItem(901, 2, true), new DialogPassage.RequiredItem(902, 1, false)),
                new MapPosition(AMAKNA, 150));

        inventories.give(player.id(), relic, 1, List.of());
        inventories.give(player.id(), brooch, 1, List.of());
        assertThat(passages.pay(player.id(), passage)).isFalse();
        assertThat(inventories.of(player.id()).carried(901)).isEqualTo(1);

        inventories.give(player.id(), relic, 2, List.of());
        assertThat(passages.pay(player.id(), passage)).isTrue();
        assertThat(inventories.of(player.id()).carried(901)).isEqualTo(1);
        assertThat(inventories.of(player.id()).carried(902)).isEqualTo(1);
    }

    @Test
    void aPaidAnswerTakesItsPriceOnceAndRefusesWhoCannotPayOrAlreadyOwnsTheGoods() {
        ItemTemplate paint = new ItemTemplate(901, "Peinture", 24, ItemSuperType.QUEST, 1, 1, 0, List.of());
        npcs.saveQuestions(List.of(new NpcQuestion(5, List.of(), List.of(51, 52)),
                new NpcQuestion(6, List.of(), List.of(12))));
        npcs.saveGreeting(ASTRUB, 101, 5);
        List<DialogPassage.RequiredItem> price = List.of(new DialogPassage.RequiredItem(901, 2, true));
        npcs.saveAnswers(List.of(
                new NpcAnswer(51, List.of(new AnswerAction.Pay(100, price, OptionalInt.of(500), OptionalInt.of(6)),
                        new AnswerAction.GiveItem(500, 1), new AnswerAction.PointCompass(AMAKNA))),
                new NpcAnswer(52, List.of(new AnswerAction.Pay(0, price, OptionalInt.empty(), OptionalInt.empty()),
                        new AnswerAction.GiveItem(500, 1)))));
        Gifts gifts = new Gifts(new InMemoryItemTemplates().save(new ItemTemplate(500, "Masque", 33,
                ItemSuperType.FOOD, 1, 1, 10, List.of())), inventories, new SplittableRandom(3));
        TalkToNpcService trader = new TalkToNpcService(presence, maps, populations, npcs, teleport, gifts, banks,
                Optional.empty(), Optional.empty(), Optional.of(new Passages(npcs, inventories, clock)));
        inventories.give(player.id(), paint, 4, List.of());

        // Sans kamas, le PNJ s'explique et ne prend rien.
        trader.startDialog(player.id(), -2);
        assertThat(trader.answer(player.id(), 5, 51))
                .isEqualTo(new DialogStep.Question(-2, 6, List.of(), List.of(12)));
        assertThat(inventories.of(player.id()).carried(901)).isEqualTo(4);

        inventories.giveKamas(player.id(), 250);
        connection.received().clear();
        trader.startDialog(player.id(), -2);
        assertThat(trader.answer(player.id(), 5, 51)).isEqualTo(new DialogStep.Ended());
        assertThat(inventories.of(player.id()).carried(901)).isEqualTo(2);
        assertThat(inventories.of(player.id()).carried(500)).isEqualTo(1);
        assertThat(inventories.kamasOf(player.id())).contains(new Kamas(150));
        assertThat(connection.received()).contains(new PartyNotification.CompassPointed(new MapCoordinates(3, 4, 0)));

        // Il a déjà l'objet : rien n'est vendu deux fois.
        trader.startDialog(player.id(), -2);
        assertThat(trader.answer(player.id(), 5, 51)).isInstanceOf(DialogStep.Question.class);
        assertThat(inventories.kamasOf(player.id())).contains(new Kamas(150));

        inventories.take(player.id(), 901, 2);
        connection.received().clear();
        trader.startDialog(player.id(), -2);
        assertThat(trader.answer(player.id(), 5, 52)).isEqualTo(new DialogStep.Ended());
        assertThat(connection.received()).anyMatch(ChatNotification.Information.class::isInstance);
        assertThat(inventories.of(player.id()).carried(500)).isEqualTo(1);

        // Sa propre monnaie s'ajoute au prix, chez lui seulement.
        npcs.saveCurrency(101, 901);
        npcs.saveQuestions(List.of(new NpcQuestion(5, List.of(), List.of(51, 52, 53))));
        npcs.saveAnswers(List.of(new NpcAnswer(53, List.of(new AnswerAction.Pay(0, List.of(), OptionalInt.empty(),
                OptionalInt.empty(), 1), new AnswerAction.GiveItem(500, 1)))));
        inventories.give(player.id(), paint, 3, List.of());
        trader.startDialog(player.id(), -2);
        trader.answer(player.id(), 5, 53);
        assertThat(inventories.of(player.id()).carried(901)).isEqualTo(2);
        assertThat(inventories.of(player.id()).carried(500)).isEqualTo(2);
    }

    @Test
    void dialogEndsWhenNothingFollowsAndMuteNpcsRefuse() {
        talk.startDialog(player.id(), -1);
        assertThat(talk.answer(player.id(), 1, 12)).isEqualTo(new DialogStep.Ended());
        talk.startDialog(player.id(), -1);
        talk.answer(player.id(), 1, 11);
        assertThat(talk.answer(player.id(), 2, 22)).isEqualTo(new DialogStep.Ended());
        assertThat(talk.startDialog(player.id(), -2)).isInstanceOf(DialogStep.Refused.class);
        assertThat(talk.startDialog(player.id(), -9)).isInstanceOf(DialogStep.Refused.class);
    }

    @Test
    void answersCanGiveItemsAndKamasBeforeClosing() {
        talk.startDialog(player.id(), -1);
        talk.answer(player.id(), 1, 11);

        assertThat(talk.answer(player.id(), 2, 23)).isEqualTo(new DialogStep.Ended());

        assertThat(inventoryRepository.load(player.id()).items()).singleElement().satisfies(item -> {
            assertThat(item.template().id()).isEqualTo(500);
            assertThat(item.quantity()).isEqualTo(2);
        });
        assertThat(presence.find(player.id()).orElseThrow().character().kamas()).isEqualTo(new Kamas(150));
        assertThat(characters.findById(player.id()).orElseThrow().kamas()).isEqualTo(new Kamas(150));
        assertThat(connection.received()).contains(new ItemNotification.ItemsReceived(500, 2),
                new ItemNotification.KamasReceived(150));
    }

    @Test
    void theBankerTellsTheBankCostThenAsksToOpenTheBank() {
        ItemTemplate bread = new ItemTemplate(500, "Pain d'Incarnam", 33, ItemSuperType.FOOD, 1, 1, 10, List.of());
        banks.add(player.accountId(), new ItemDraft(bread, 40, Optional.empty(), List.of()));
        banks.add(player.accountId(), new ItemDraft(bread, 1, Optional.empty(), List.of(new ItemEffect(110, 5, 5))));
        int banker = populations.of(maps.findById(ASTRUB).orElseThrow()).npcs().stream()
                .filter(npc -> npc.template().id() == 102).findFirst().orElseThrow().actorId();

        assertThat(talk.startDialog(player.id(), banker))
                .isEqualTo(new DialogStep.Question(banker, 3, List.of("2"), List.of(31)));
        assertThat(talk.answer(player.id(), 3, 31)).isEqualTo(new DialogStep.BankRequested());
        assertThat(talk.answer(player.id(), 3, 31)).isInstanceOf(DialogStep.Refused.class);
    }

    @Test
    void zaapsAreDiscoveredByVisitingTheirMap() {
        assertThat(zaap.open(player.id())).isEqualTo(new UseZaapUseCase.Opened(ASTRUB, List.of(
                new UseZaapUseCase.Destination(ASTRUB, 0))));
        assertThat(zaap.travel(player.id(), AMAKNA)).as("unknown zaap").isEmpty();

        teleport.teleport(player.id(), AMAKNA, OptionalInt.empty());
        describeMap.describeMapOf(player.id());
        describeMap.describeMapOf(player.id());

        assertThat(connection.received()).filteredOn(MapNotification.ZaapDiscovered.class::isInstance).hasSize(1);
        assertThat(knownZaaps.findKnown(player.id())).containsExactlyInAnyOrder(ASTRUB, AMAKNA);
    }

    @Test
    void zaapListsTheKnownZaapsOfItsSuperAreaAndTravelsForKamas() {
        knownZaaps.add(player.id(), KnownZaapRepository.EVERY_ZAAP);
        assertThat(zaap.open(player.id())).isEqualTo(new UseZaapUseCase.Opened(ASTRUB, List.of(
                new UseZaapUseCase.Destination(ASTRUB, 0), new UseZaapUseCase.Destination(AMAKNA, 50))));

        inventories.setKamas(player.id(), new Kamas(49));
        assertThat(zaap.travel(player.id(), AMAKNA)).as("one kama short").isEmpty();
        inventories.setKamas(player.id(), new Kamas(60));

        assertThat(zaap.travel(player.id(), EMPTY)).isEmpty();
        assertThat(zaap.travel(player.id(), DUTY_FREE)).isEmpty();
        assertThat(zaap.travel(player.id(), AMAKNA)).hasValueSatisfying(teleported -> {
            assertThat(teleported.map().id()).isEqualTo(AMAKNA);
            assertThat(teleported.cellId()).isEqualTo(300);
        });
        assertThat(inventories.kamasOf(player.id())).contains(new Kamas(10));

        teleport.teleport(player.id(), EMPTY, OptionalInt.empty());
        assertThat(zaap.open(player.id())).isEqualTo(new UseZaapUseCase.NoZaapHere());
        assertThat(zaap.travel(player.id(), ASTRUB)).isEmpty();
    }

    @Test
    void aVipTravelsByZaapFromAnyMapAtTheUsualPrice() {
        knownZaaps.add(player.id(), KnownZaapRepository.EVERY_ZAAP);
        teleport.teleport(player.id(), EMPTY, OptionalInt.empty());
        assertThat(zaap.openAnywhere(player.id())).isEqualTo(new UseZaapUseCase.Refused("Réservé aux abonnés VIP."));

        remoteRefusal = null;
        List<UseZaapUseCase.Destination> destinations = ((UseZaapUseCase.Opened) zaap.openAnywhere(player.id()))
                .destinations();
        assertThat(destinations).extracting(UseZaapUseCase.Destination::mapId).containsExactly(ASTRUB, AMAKNA);
        assertThat(zaap.open(player.id())).as("there is still no zaap here").isEqualTo(new UseZaapUseCase.NoZaapHere());
        assertThat(zaap.save(player.id())).as("one saves only in front of a zaap").isEmpty();

        inventories.setKamas(player.id(), new Kamas(1000));
        remoteRefusal = "en combat";
        assertThat(zaap.travel(player.id(), ASTRUB)).as("checked again when leaving").isEmpty();
        remoteRefusal = null;
        assertThat(zaap.travel(player.id(), ASTRUB)).isPresent();
        assertThat(inventories.kamasOf(player.id())).contains(new Kamas(1000 - destinations.getFirst().cost()));
    }

    @Test
    void aVipWithoutAnyZaapNearbyIsTold() {
        remoteRefusal = null;
        maps.place(EMPTY, "Nulle part", "Nulle part", "Nulle part");
        teleport.teleport(player.id(), EMPTY, OptionalInt.empty());

        assertThat(zaap.openAnywhere(player.id())).isEqualTo(new UseZaapUseCase.Refused(
                "Tu ne connais aucun zaap accessible depuis cette région."));
    }

    @Test
    void savingAtAZaapMovesTheMarkOfTheList() {
        teleport.teleport(player.id(), AMAKNA, OptionalInt.empty());
        zaap.save(player.id());

        assertThat(zaap.open(player.id())).isInstanceOfSatisfying(UseZaapUseCase.Opened.class,
                opened -> assertThat(opened.savedMapId()).isEqualTo(AMAKNA));
    }

    @Test
    void aZaapWithoutLinksStaysInItsSuperArea() {
        knownZaaps.add(player.id(), KnownZaapRepository.EVERY_ZAAP);
        teleport.teleport(player.id(), DUTY_FREE, OptionalInt.empty());

        assertThat(zaap.open(player.id())).isEqualTo(new UseZaapUseCase.Opened(ASTRUB, List.of(
                new UseZaapUseCase.Destination(DUTY_FREE, 0))));
        assertThat(zaap.travel(player.id(), ASTRUB)).isEmpty();
    }

    @Test
    void oneWayLinksAreFreeAndDoNotLeadBack() {
        knownZaaps.add(player.id(), AMAKNA);
        zaaps.linkOneWay(DUTY_FREE, AMAKNA);
        teleport.teleport(player.id(), DUTY_FREE, OptionalInt.empty());
        describeMap.describeMapOf(player.id());

        assertThat(zaap.open(player.id())).isEqualTo(new UseZaapUseCase.Opened(ASTRUB, List.of(
                new UseZaapUseCase.Destination(DUTY_FREE, 0), new UseZaapUseCase.Destination(AMAKNA, 0))));
        assertThat(zaap.travel(player.id(), ASTRUB)).as("not linked").isEmpty();
        assertThat(zaap.travel(player.id(), AMAKNA)).hasValueSatisfying(teleported ->
                assertThat(teleported.cellId()).isEqualTo(300));
        assertThat(zaap.travel(player.id(), DUTY_FREE)).as("no way back").isEmpty();
    }

    @Test
    void oneWayLinksLeadToDiscoveredZaapsOrToIncarnamWithoutAny() {
        int incarnam = AMAKNA;
        int farAway = EMPTY;
        maps.place(incarnam, "Champs", "Incarnam", "Zone de départ");
        zaaps.saveAll(List.of(new Zaap(new MapPosition(farAway, 310))));
        zaaps.linkOneWay(DUTY_FREE, incarnam, farAway);
        teleport.teleport(player.id(), DUTY_FREE, OptionalInt.empty());
        describeMap.describeMapOf(player.id());
        UseZaapUseCase.Destination here = new UseZaapUseCase.Destination(DUTY_FREE, 0);

        assertThat(zaap.open(player.id())).as("nobody gets stuck").isEqualTo(new UseZaapUseCase.Opened(ASTRUB,
                List.of(here, new UseZaapUseCase.Destination(incarnam, 0))));
        assertThat(zaap.travel(player.id(), farAway)).as("not discovered").isEmpty();

        knownZaaps.add(player.id(), farAway);
        assertThat(zaap.open(player.id())).isEqualTo(new UseZaapUseCase.Opened(ASTRUB,
                List.of(here, new UseZaapUseCase.Destination(farAway, 0))));
        assertThat(zaap.travel(player.id(), incarnam)).as("not discovered").isEmpty();
    }

    @Test
    void aSoulGoesToAPhoenixOfItsSuperAreaAndComesBackToLife() {
        statues.add(new PhoenixStatue(new MapPosition(DUTY_FREE, 200), Optional.of(new MapPosition(DUTY_FREE, 260))));
        statues.add(new PhoenixStatue(new MapPosition(EMPTY, 200), Optional.empty()));
        statues.add(new PhoenixStatue(new MapPosition(AMAKNA, 200), Optional.of(new MapPosition(AMAKNA, 260))));
        assertThat(afterlife.releaseSoul(player.id())).as("alive").isEmpty();

        energies.change(player.id(), Energy.of(0));
        assertThat(connection.received()).contains(new CharacterNotification.LifeStateChanged(LifeState.TOMB));
        afterlife.approachPhoenix(player.id());
        assertThat(afterlife.stateOf(player.id())).isEqualTo(LifeState.TOMB);
        assertThat(afterlife.releaseSoul(player.id())).hasValueSatisfying(map ->
                assertThat(map.id()).isEqualTo(AMAKNA));
        assertThat(afterlife.stateOf(player.id())).isEqualTo(LifeState.GHOST);
        assertThat(afterlife.releaseSoul(player.id())).as("already released").isEmpty();

        afterlife.approachPhoenix(player.id());
        assertThat(afterlife.stateOf(player.id())).as("too far from the statue").isEqualTo(LifeState.GHOST);
        teleport.teleport(player.id(), AMAKNA, OptionalInt.of(201));
        afterlife.approachPhoenix(player.id());
        assertThat(characters.findById(player.id()).orElseThrow().energy()).isEqualTo(Energy.of(1_000));
        assertThat(connection.received()).contains(new CharacterNotification.LifeStateChanged(LifeState.ALIVE));
    }

    @Test
    void zaapisTravelInsideTheirCityForAFewKamas() {
        assertThat(zaapi.open(player.id())).isEmpty();
        zaapis.addCity(new Zaapi(new MapPosition(ASTRUB, 268)), new Zaapi(new MapPosition(AMAKNA, 300)));
        zaapis.addCity(new Zaapi(new MapPosition(DUTY_FREE, 239)));
        assertThat(zaapi.open(player.id())).contains(
                new UseZaapiUseCase.ZaapiMenu(ASTRUB, List.of(ASTRUB, AMAKNA), 20));

        inventories.setKamas(player.id(), new Kamas(19));
        assertThat(zaapi.travel(player.id(), AMAKNA)).as("one kama short").isEmpty();
        inventories.setKamas(player.id(), new Kamas(50));
        assertThat(zaapi.travel(player.id(), DUTY_FREE)).as("another city").isEmpty();
        assertThat(zaapi.travel(player.id(), ASTRUB)).as("already here").isEmpty();
        assertThat(zaapi.travel(player.id(), EMPTY)).isEmpty();
        assertThat(inventories.kamasOf(player.id())).contains(new Kamas(50));

        assertThat(zaapi.travel(player.id(), AMAKNA)).hasValueSatisfying(teleported -> {
            assertThat(teleported.map().id()).isEqualTo(AMAKNA);
            assertThat(teleported.cellId()).isEqualTo(300);
        });
        assertThat(inventories.kamasOf(player.id())).contains(new Kamas(30));

        teleport.teleport(player.id(), EMPTY, OptionalInt.empty());
        assertThat(zaapi.travel(player.id(), AMAKNA)).as("no zaapi here").isEmpty();
    }

    @Test
    void citizensPayHalfThePriceForTheZaapisOfTheirCity() {
        maps.place(ASTRUB, "Centre-ville", "Bonta", "Amakna");
        zaapis.addCity(new Zaapi(new MapPosition(ASTRUB, 268)), new Zaapi(new MapPosition(AMAKNA, 300)));

        allegiances().join(player.id(), Alignment.BRAKMAR);
        assertThat(zaapi.open(player.id()).orElseThrow().cost()).as("a Brakmarian in Bonta").isEqualTo(20);
        allegiances().join(player.id(), Alignment.BONTA);
        assertThat(zaapi.open(player.id()).orElseThrow().cost()).isEqualTo(10);
    }

    private Allegiances allegiances() {
        return new Allegiances(characters, presence, new Progressions(characters, presence, new FixedExperience(),
                new Spellbooks(new InMemorySpellbookRepository(), new FixedBreeds()), inventories), clock);
    }

    @Test
    void recruitersOnlyOfferTheirAnswersToWhoMayTakeThem() {
        Allegiances allegiances = allegiances();
        TalkToNpcService recruiter = new TalkToNpcService(presence, maps, populations, npcs, teleport,
                new Gifts(new InMemoryItemTemplates(), inventories, new SplittableRandom(3)), banks, Optional.empty(),
                Optional.empty(), Optional.empty(),
                Optional.of(new DialogConditions(inventories, new Wearers(new InMemoryCharacterQuestRepository()), allegiances,
                        new Spellbooks(new InMemorySpellbookRepository(), new FixedBreeds()))),
                Optional.of(allegiances));
        npcs.saveQuestions(List.of(
                new NpcQuestion(7, List.of(), List.of(71, 72), Map.of(71, ItemConditions.parse("Ps=0")),
                        List.of(new NpcQuestion.Redirect(ItemConditions.parse("Ps=1"), 8))),
                new NpcQuestion(8, List.of(), List.of(81, 82), Map.of(82, ItemConditions.parse("AD<14")), List.of())));
        npcs.saveAnswers(List.of(
                new NpcAnswer(71, List.of(new AnswerAction.JoinAlignment(Alignment.BONTA),
                        new AnswerAction.AskQuestion(8))),
                new NpcAnswer(72, List.of(new AnswerAction.EndDialog()))));
        npcs.saveGreeting(ASTRUB, 101, 7);

        assertThat(recruiter.startDialog(player.id(), -2))
                .isEqualTo(new DialogStep.Question(-2, 7, List.of(), List.of(71, 72)));
        assertThat(recruiter.answer(player.id(), 7, 71))
                .isEqualTo(new DialogStep.Question(-2, 8, List.of(), List.of(81, 82)));
        assertThat(allegiances.of(player.id()).alignment()).isEqualTo(Alignment.BONTA);

        clock.advance(Duration.ofDays(14));
        assertThat(recruiter.startDialog(player.id(), -2)).as("a citizen hears something else")
                .isEqualTo(new DialogStep.Question(-2, 8, List.of(), List.of(81)));
        assertThat(recruiter.answer(player.id(), 8, 82)).as("not offered").isInstanceOf(DialogStep.Refused.class);
    }

    @Test
    void someWordsTeachAnEmoteAndOnlyAtTheRightHour() {
        KnownEmotes emotes = new KnownEmotes(presence, new InMemoryEmoteRepository(), inventories, List.of());
        npcs.saveQuestions(List.of(
                new NpcQuestion(7, List.of(), List.of(), Map.of(),
                        List.of(new NpcQuestion.Redirect(ItemConditions.NONE, 8, OptionalInt.of(0)))),
                new NpcQuestion(8, List.of(), List.of(), Map.of(), List.of(), List.of(10))));
        npcs.saveGreeting(ASTRUB, 101, 7);
        talk.teachEmotesWith(emotes);

        talk.tellHourWith(() -> 23);
        assertThat(talk.startDialog(player.id(), -2)).isEqualTo(new DialogStep.Question(-2, 7, List.of(), List.of()));
        assertThat(emotes.of(player.id()).knows(10)).isFalse();

        talk.tellHourWith(() -> 0);
        assertThat(talk.startDialog(player.id(), -2)).isEqualTo(new DialogStep.Question(-2, 8, List.of(), List.of()));
        assertThat(emotes.of(player.id()).knows(10)).isTrue();
    }

    @Test
    void savingAtAZaapKeepsItsArrivalAsTheSavePoint() {
        assertThat(zaap.save(player.id())).hasValue(ASTRUB);
        assertThat(characters.findSavePoint(player.id())).contains(new MapPosition(ASTRUB, 268));

        teleport.teleport(player.id(), EMPTY, OptionalInt.empty());
        assertThat(zaap.save(player.id())).isEmpty();
    }
}
