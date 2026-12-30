package fr.emu129.application.service.quest;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedBreeds;
import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryBankRepository;
import fr.emu129.application.fake.InMemoryCharacterJobRepository;
import fr.emu129.application.fake.InMemoryCharacterQuestRepository;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryCombatData;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryItemTemplates;
import fr.emu129.application.fake.InMemoryJobCatalog;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryMonsterRepository;
import fr.emu129.application.fake.InMemoryNpcRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemoryQuestRepository;
import fr.emu129.application.fake.InMemorySpellbookRepository;
import fr.emu129.application.fake.InMemoryTeleporters;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.admin.ConsoleReply.ConsoleLine;
import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.in.npc.DialogStep;
import fr.emu129.application.port.in.quest.QuestJournalEntry;
import fr.emu129.application.port.in.quest.QuestJournalPage;
import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.ItemNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.QuestNotification;
import fr.emu129.application.service.admin.AdminConsoleService;
import fr.emu129.application.service.admin.CombatCommands;
import fr.emu129.application.service.admin.ConsoleCommandRegistry;
import fr.emu129.application.service.admin.FightCommands;
import fr.emu129.application.service.admin.GiftCommands;
import fr.emu129.application.service.admin.LevelCommands;
import fr.emu129.application.service.admin.MapCommands;
import fr.emu129.application.service.admin.QuestCommands;
import fr.emu129.application.service.admin.TravelCommands;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.character.Spellbooks;
import fr.emu129.application.service.fight.DropConditions;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.game.TeleportService;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.job.Jobs;
import fr.emu129.application.service.npc.TalkToNpcService;
import fr.emu129.application.service.vitality.Energies;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.application.service.world.ReadDocumentService;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.InventoryChange;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemConditions;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.SoulStone;
import fr.emu129.domain.item.SoulVessel;
import fr.emu129.domain.job.CharacterJob;
import fr.emu129.domain.job.JobOptions;
import fr.emu129.domain.monster.DropCondition;
import fr.emu129.domain.monster.MonsterLoot;
import fr.emu129.domain.monster.SummonedMonster;
import fr.emu129.domain.npc.AnswerAction;
import fr.emu129.domain.npc.Npc;
import fr.emu129.domain.npc.NpcAnswer;
import fr.emu129.domain.npc.NpcQuestion;
import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.npc.NpcTemplate;
import fr.emu129.domain.quest.ObjectiveType;
import fr.emu129.domain.quest.Quest;
import fr.emu129.domain.quest.QuestGreeting;
import fr.emu129.domain.quest.QuestObjective;
import fr.emu129.domain.quest.QuestProgress;
import fr.emu129.domain.quest.QuestReward;
import fr.emu129.domain.quest.QuestStep;
import fr.emu129.domain.scene.MapPopulator;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;
import fr.emu129.domain.world.ReadableDocument;

/**
 * Les quêtes d'Incarnam de la base (183 « Bienvenue ! », 184 « Piou ») et une quête en deux étapes : se prendre au
 * détour d'un dialogue, s'afficher dans le journal, avancer et se terminer avec sa récompense.
 */
class QuestsTest {

    private static final int MAP = 10337;
    private static final int OTHER_MAP = 10338;
    private static final int WELCOME_NPC = 868;
    private static final int PIOU_NPC = 869;
    private static final int TRAINER_NPC = 843;
    private static final int WHEAT = 289;
    private static final int FLAX = 421;
    private static final int FEATHER = 6897;
    private static final int PLUSSAIN = 8537;
    private static final int TOFU = 970;

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final Lives lives = new Lives(characters, presence, new TestClock());
    private final RecordingEventPublisher events = new RecordingEventPublisher();
    private final Inventories inventories = new Inventories(new InMemoryInventoryRepository(), characters, presence,
            new FixedExperience(), lives);
    private final EnterGameService enterGame = new EnterGameService(maps, inventories, presence, events, characters,
            new MapPosition(MAP, 311));
    private final InMemoryNpcRepository npcs = new InMemoryNpcRepository();
    private final MapPopulations populations = new MapPopulations(npcs, new InMemoryMonsterRepository(),
            new InMemoryTeleporters(), new MapPopulator(new SplittableRandom(1)));
    private final TeleportService teleport = new TeleportService(presence, maps, characters, events);
    private final InMemoryItemTemplates templates = new InMemoryItemTemplates();
    private final Gifts gifts = new Gifts(templates, inventories, new SplittableRandom(1));
    private final Spellbooks spellbooks = new Spellbooks(new InMemorySpellbookRepository(), new FixedBreeds());
    private final Progressions progressions = new Progressions(characters, presence, new FixedExperience(),
            spellbooks, inventories);
    private final InMemoryQuestRepository questData = new InMemoryQuestRepository();
    private final InMemoryCharacterQuestRepository saved = new InMemoryCharacterQuestRepository();
    private final Quests quests = new Quests(questData, saved, presence, progressions, gifts, inventories,
            spellbooks);
    private final TalkToNpcService talk = new TalkToNpcService(presence, maps, populations, npcs, teleport, gifts,
            new InMemoryBankRepository(), Optional.empty(), Optional.of(quests));
    private final TravelCommands travel = new TravelCommands(
            teleport, maps);
    private final AdminConsoleService console = new AdminConsoleService(presence, travel, new ConsoleCommandRegistry(List.of(
            travel,
            new GiftCommands(gifts, progressions),
            new LevelCommands(progressions),
            new CombatCommands(new InMemoryCombatData(), new InMemoryMonsterRepository(), progressions,
                    inventories, lives, new Energies(characters, presence)),
            new MapCommands(presence, maps, populations, npcs, new InMemoryMonsterRepository(),
                    new SplittableRandom(1)),
            new FightCommands(character -> false),
            new QuestCommands(quests, progressions))));
    private final RecordingConnection connection = new RecordingConnection();
    private final PlayerCharacter player;

    QuestsTest() {
        maps.saveAll(List.of(map(MAP), map(OTHER_MAP)));
        npcs.saveTemplates(List.of(
                new NpcTemplate(WELCOME_NPC, "Evayée Doureve", 101, 100, 100, 1, -1, -1, -1, "0,0,0,0,0", -1, 0, 3706),
                new NpcTemplate(PIOU_NPC, "Piou", 1212, 100, 100, 1, -1, -1, -1, "0,0,0,0,0", 4, 0, 3710)));
        npcs.saveSpawns(List.of(new NpcSpawn(WELCOME_NPC, new MapPosition(MAP, 225), Orientation.SOUTH_WEST),
                new NpcSpawn(PIOU_NPC, new MapPosition(MAP, 240), Orientation.SOUTH_WEST)));
        // Dialogues de la base (V46) : accueil, prise de la quête, fin selon la réponse choisie.
        npcs.saveQuestions(List.of(question(3706, 3248), question(3707, 3250, 3249), question(3713),
                question(3710, 3266), question(3712), question(3722), question(3711)));
        npcs.saveAnswers(List.of(
                new NpcAnswer(3248, List.of(new AnswerAction.StartQuest(183), new AnswerAction.AskQuestion(3707))),
                new NpcAnswer(3250, List.of(new AnswerAction.GiveExperience(5),
                        new AnswerAction.CompleteObjective(756), new AnswerAction.EndDialog())),
                new NpcAnswer(3266, List.of(new AnswerAction.StartQuest(184), new AnswerAction.EndDialog()))));
        questData.save(new Quest(183, List.of(new QuestStep(348, List.of(QuestObjective.talkTo(756, WELCOME_NPC)),
                        QuestReward.NONE))))
                .completeThroughDialog(756)
                .greet(WELCOME_NPC, new QuestGreeting(183, QuestGreeting.When.AVAILABLE, 3706))
                .greet(WELCOME_NPC, new QuestGreeting(183, QuestGreeting.When.ONGOING, 3707))
                .greet(WELCOME_NPC, new QuestGreeting(183, QuestGreeting.When.FINISHED, 3713));
        questData.save(new Quest(184, List.of(new QuestStep(349, List.of(QuestObjective.bring(757, PIOU_NPC, WHEAT, 6),
                        QuestObjective.bring(785, PIOU_NPC, FLAX, 6)),
                        new QuestReward(250, 0, List.of(new QuestReward.Item(FEATHER, 2),
                                new QuestReward.Item(PLUSSAIN, 1)), List.of())))))
                .greet(PIOU_NPC, new QuestGreeting(184, QuestGreeting.When.AVAILABLE, 3710))
                .greet(PIOU_NPC, new QuestGreeting(184, QuestGreeting.When.ITEMS_BROUGHT, 3722))
                .greet(PIOU_NPC, new QuestGreeting(184, QuestGreeting.When.ONGOING, 3712))
                .greet(PIOU_NPC, new QuestGreeting(184, QuestGreeting.When.FINISHED, 3711));
        // Deux étapes : découvrir une carte et vaincre deux tofus, puis retourner voir Piou.
        questData.save(new Quest(900, List.of(
                new QuestStep(901, List.of(QuestObjective.discover(9011, OTHER_MAP),
                        QuestObjective.defeat(9012, TOFU, 2)), new QuestReward(0, 30, List.of(), List.of())),
                new QuestStep(902, List.of(new QuestObjective(9021, ObjectiveType.RETURN_TO_NPC, PIOU_NPC, 0, 0, 1)),
                        QuestReward.NONE))));
        // Sans dialogue dédié : aller voir Evayée en lui rapportant du blé, puis retourner voir Piou.
        questData.save(new Quest(910, List.of(
                new QuestStep(911, List.of(QuestObjective.talkTo(9111, WELCOME_NPC),
                        QuestObjective.bring(9112, WELCOME_NPC, WHEAT, 2)), QuestReward.NONE),
                new QuestStep(912, List.of(new QuestObjective(9121, ObjectiveType.RETURN_TO_NPC, PIOU_NPC, 0, 0, 1)),
                        new QuestReward(0, 15, List.of(), List.of())))));
        templates.save(resource(WHEAT, "Blé"), resource(FLAX, "Fleur de Lin"), resource(FEATHER, "Plume de Piou Bleu"),
                resource(PLUSSAIN, "Le Plussain"));
        player = characters.add(new CharacterDraft(new AccountId(1), new CharacterName("Aventurier"), Breed.IOP,
                Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(MAP, 100)));
        enterGame.enterGame(player, connection, true);
        connection.received().clear();
    }

    @Test
    void aWantedPosterIsReadUpCloseAndStartsItsQuestOnce() {
        ReadableDocument poster = new ReadableDocument(61, "0802081743", OptionalInt.of(900));
        ReadableDocument farPoster = new ReadableDocument(63, "0706251124", OptionalInt.of(910));
        ReadDocumentService documents = new ReadDocumentService(presence, maps,
                mapId -> mapId == MAP ? Map.of(101, poster, 400, farPoster) : Map.of(), quests);

        assertThat(documents.read(player.id(), 102)).as("nothing there").isFalse();
        assertThat(documents.read(player.id(), 400)).as("too far").isFalse();
        assertThat(documents.acceptQuest(player.id(), 910)).as("too far").isFalse();
        assertThat(connection.received()).isEmpty();

        assertThat(documents.read(player.id(), 101)).isTrue();
        assertThat(connection.received()).containsExactly(new MapNotification.DocumentOpened(poster));

        assertThat(documents.acceptQuest(player.id(), 183)).as("no poster offers it").isFalse();
        assertThat(documents.acceptQuest(player.id(), 900)).isTrue();
        assertThat(connection.received()).contains(new QuestNotification.QuestStarted(900));
        assertThat(documents.acceptQuest(player.id(), 900)).as("already started").isFalse();
    }

    @Test
    void theWelcomeQuestIsTakenShownAndFinishedThroughTheDialog() {
        DialogStep greeting = talk.startDialog(player.id(), actorOf(WELCOME_NPC));
        assertThat(greeting).isInstanceOfSatisfying(DialogStep.Question.class,
                question -> assertThat(question.questionId()).isEqualTo(3706));

        DialogStep next = talk.answer(player.id(), 3706, 3248);

        assertThat(next).isInstanceOfSatisfying(DialogStep.Question.class,
                question -> assertThat(question.questionId()).isEqualTo(3707));
        assertThat(connection.received()).contains(new QuestNotification.QuestStarted(183));
        assertThat(quests.journal(player.id())).containsExactly(new QuestJournalEntry(183, false));
        assertThat(quests.page(player.id(), 183)).contains(new QuestJournalPage(183, 348,
                List.of(new QuestJournalPage.Objective(756, false)), List.of(), List.of()));

        talk.leaveDialog(player.id());
        assertThat(talk.startDialog(player.id(), actorOf(WELCOME_NPC))).isInstanceOfSatisfying(
                DialogStep.Question.class, question -> assertThat(question.questionId()).isEqualTo(3707));
        connection.received().clear();

        assertThat(talk.answer(player.id(), 3707, 3250)).isEqualTo(new DialogStep.Ended());

        assertThat(connection.received()).contains(new CharacterNotification.ExperienceGained(5),
                new QuestNotification.QuestFinished(183));
        assertThat(characters.findById(player.id()).orElseThrow().progress().experience()).isEqualTo(5);
        assertThat(quests.journal(player.id())).containsExactly(new QuestJournalEntry(183, true));
        assertThat(quests.page(player.id(), 183)).isEmpty();
        assertThat(talk.startDialog(player.id(), actorOf(WELCOME_NPC))).isInstanceOfSatisfying(
                DialogStep.Question.class, question -> assertThat(question.questionId()).isEqualTo(3713));
    }

    @Test
    void piouTakesTheItemsOnlyWhenAllAreBroughtThenGivesTheReward() {
        talk.startDialog(player.id(), actorOf(PIOU_NPC));
        talk.answer(player.id(), 3710, 3266);
        assertThat(quests.find(player.id(), 184)).contains(new QuestProgress(184, 349, Set.of(), false));
        gifts.giveItem(player.id(), WHEAT, 6, false);
        gifts.giveItem(player.id(), FLAX, 5, false);
        connection.received().clear();

        // Il manque une fleur de lin : rien n'est pris.
        assertThat(talk.startDialog(player.id(), actorOf(PIOU_NPC))).isInstanceOfSatisfying(
                DialogStep.Question.class, question -> assertThat(question.questionId()).isEqualTo(3712));
        assertThat(carried(WHEAT)).isEqualTo(6);

        gifts.giveItem(player.id(), FLAX, 3, false);
        connection.received().clear();
        assertThat(talk.startDialog(player.id(), actorOf(PIOU_NPC))).isInstanceOfSatisfying(
                DialogStep.Question.class, question -> assertThat(question.questionId()).isEqualTo(3722));

        assertThat(carried(WHEAT)).isZero();
        assertThat(carried(FLAX)).isEqualTo(2);
        assertThat(carried(FEATHER)).isEqualTo(2);
        assertThat(carried(PLUSSAIN)).isEqualTo(1);
        assertThat(connection.received()).contains(new ItemNotification.ItemsGiven(WHEAT, 6),
                new ItemNotification.ItemsGiven(FLAX, 6), new CharacterNotification.ExperienceGained(250),
                new ItemNotification.ItemsReceived(FEATHER, 2), new QuestNotification.QuestFinished(184));
        assertThat(characters.findById(player.id()).orElseThrow().progress().experience()).isEqualTo(250);
        assertThat(talk.startDialog(player.id(), actorOf(PIOU_NPC))).isInstanceOfSatisfying(
                DialogStep.Question.class, question -> assertThat(question.questionId()).isEqualTo(3711));
    }

    /** Le fragment d'Aerafal, porté avec le Dofus Emeraude, se charge en combat puis se remet à Jack Kitshan. */
    @Test
    void aFullDofusFragmentIsHandedOverAndRevived() {
        SoulVessel aerafal = new SoulVessel(13081, 60, Set.of(737), Set.of(TOFU), List.of(3998, 3990));
        SoulVessels vessels = new SoulVessels(id -> id == 13081 ? Optional.of(aerafal) : Optional.empty(), inventories,
                quests);
        questData.save(new Quest(557, List.of(new QuestStep(1251, List.of(freeObjective(3998)),
                new QuestReward(0, 0, List.of(new QuestReward.Item(FEATHER, 1)), List.of())))));
        questData.save(new Quest(556, List.of(new QuestStep(1250, List.of(freeObjective(3990), freeObjective(3991)),
                QuestReward.NONE))));
        quests.start(player.id(), 557);
        quests.start(player.id(), 556);
        inventories.give(player.id(), wearable(13081), 1, List.of(new ItemEffect(SoulVessel.PROGRESS_EFFECT, 0, 0)));
        inventories.give(player.id(), wearable(737), 1, List.of());
        wear(13081, EquipmentSlot.DOFUS_1);
        List<SoulStone.Soul> souls = List.of(new SoulStone.Soul(TOFU, 20), new SoulStone.Soul(TOFU, 25));

        vessels.absorb(player.id(), souls);
        assertThat(chargeOf(13081)).as("without its Dofus").isZero();
        wear(737, EquipmentSlot.DOFUS_2);
        vessels.absorb(player.id(), souls);
        assertThat(chargeOf(13081)).isEqualTo(45);
        vessels.handOver(player.id());
        assertThat(carried(FEATHER)).as("not full yet").isZero();

        vessels.absorb(player.id(), souls);
        vessels.handOver(player.id());

        assertThat(inventories.of(player.id()).items()).extracting(item -> item.template().id())
                .containsExactlyInAnyOrder(737, FEATHER);
        assertThat(quests.find(player.id(), 557).orElseThrow().finished()).isTrue();
        assertThat(quests.find(player.id(), 556).orElseThrow().completedObjectives()).containsExactly(3990);
    }

    private static QuestObjective freeObjective(int id) {
        return new QuestObjective(id, ObjectiveType.FREE_TEXT, 0, 0, 0, 1);
    }

    private static ItemTemplate wearable(int id) {
        return new ItemTemplate(id, "Dofus " + id, 23, ItemSuperType.DOFUS, 1, 1, 1, List.of());
    }

    private void wear(int templateId, EquipmentSlot slot) {
        Inventory inventory = inventories.of(player.id());
        Item item = inventory.items().stream().filter(found -> found.template().id() == templateId).findFirst()
                .orElseThrow();
        inventories.apply(player.id(), inventory, List.of(new InventoryChange.Moved(item.id(), Optional.of(slot))));
    }

    private int chargeOf(int templateId) {
        return inventories.of(player.id()).items().stream().filter(item -> item.template().id() == templateId)
                .findFirst().orElseThrow().effects().getFirst().min();
    }

    @Test
    void aStepFinishedByExplorationAndVictoryLeadsToTheNextOne() {
        assertThat(quests.start(player.id(), 900)).isTrue();
        assertThat(quests.start(player.id(), 900)).isFalse();

        quests.monstersDefeated(player.id(), Map.of(TOFU, 1));
        assertThat(quests.find(player.id(), 900).orElseThrow().completedObjectives()).isEmpty();
        // « Retourner voir » attend la fin des autres objectifs (et de l'étape).
        assertThat(quests.completeObjective(player.id(), 9021)).isFalse();

        quests.mapEntered(player.id(), OTHER_MAP);
        quests.monstersDefeated(player.id(), Map.of(TOFU, 2, 31, 1));

        assertThat(quests.find(player.id(), 900)).contains(new QuestProgress(900, 902, Set.of(), false));
        assertThat(characters.findById(player.id()).orElseThrow().kamas()).isEqualTo(new Kamas(30));
        assertThat(quests.page(player.id(), 900)).contains(new QuestJournalPage(900, 902,
                List.of(new QuestJournalPage.Objective(9021, false)), List.of(901), List.of()));
        assertThat(connection.received()).contains(new QuestNotification.QuestStarted(900),
                new QuestNotification.QuestUpdated(900));
        assertThat(quests.ongoingQuestIds(player.id())).containsExactly(900);

        assertThat(quests.completeObjective(player.id(), 9021)).isTrue();
        assertThat(quests.find(player.id(), 900).orElseThrow().finished()).isTrue();
        assertThat(quests.ongoingQuestIds(player.id())).isEmpty();
    }

    @Test
    void anotherChoiceMovesTheQuestToItsOwnSteps() {
        saveQuestWithAChoice();
        quests.start(player.id(), 920);
        assertThat(quests.page(player.id(), 920).orElseThrow().nextSteps()).as("the other path stays hidden").isEmpty();

        quests.moveToStep(player.id(), 922);

        assertThat(quests.find(player.id(), 920)).contains(new QuestProgress(920, 922, Set.of(), false));
        assertThat(connection.received()).contains(new QuestNotification.QuestUpdated(920));
        quests.completeObjective(player.id(), 9221);
        quests.moveToStep(player.id(), 921);
        assertThat(quests.find(player.id(), 920).orElseThrow().finished()).as("a finished quest stays so").isTrue();
    }

    @Test
    void anItemIsLeftOnTheMapToDiscover() {
        saveQuestWithAChoice();
        quests.start(player.id(), 920);

        quests.mapEntered(player.id(), OTHER_MAP);
        assertThat(quests.find(player.id(), 920).orElseThrow().finished()).as("empty-handed").isFalse();

        gifts.giveItem(player.id(), WHEAT, 3, false);
        quests.mapEntered(player.id(), OTHER_MAP);
        assertThat(carried(WHEAT)).isEqualTo(2);
        assertThat(quests.find(player.id(), 920).orElseThrow().finished()).as("this step ends the quest").isTrue();
    }

    @Test
    void anItemIsFoundOnTheMapAndFoundAgainWhileTheStepLasts() {
        questData.save(new Quest(960, List.of(new QuestStep(961, List.of(
                new QuestObjective(9611, ObjectiveType.DISCOVER_MAP, 0, 0, 0, 2, Set.of(OTHER_MAP), 0, WHEAT),
                QuestObjective.talkTo(9612, PIOU_NPC)), QuestReward.NONE))));
        quests.start(player.id(), 960);

        quests.mapEntered(player.id(), OTHER_MAP);
        assertThat(quests.find(player.id(), 960).orElseThrow().completedObjectives()).containsExactly(9611);
        assertThat(carried(WHEAT)).isEqualTo(2);

        quests.mapEntered(player.id(), OTHER_MAP);
        assertThat(carried(WHEAT)).as("already carried").isEqualTo(2);

        inventories.take(player.id(), WHEAT, 1);
        quests.mapEntered(player.id(), OTHER_MAP);
        assertThat(carried(WHEAT)).as("lost").isEqualTo(2);
    }

    @Test
    void aLockedItemIsOnlyFoundByWhoCarriesTheKeyAndStaysFoundOnceTheKeyIsLeft() {
        questData.save(new Quest(962, List.of(new QuestStep(963, List.of(
                new QuestObjective(9631, ObjectiveType.DISCOVER_MAP, 0, FEATHER, 0, 1, Set.of(OTHER_MAP), 0, WHEAT),
                QuestObjective.talkTo(9632, PIOU_NPC)), QuestReward.NONE))));
        quests.start(player.id(), 962);
        inventories.take(player.id(), FEATHER, carried(FEATHER));

        quests.mapEntered(player.id(), OTHER_MAP);
        assertThat(carried(WHEAT)).as("no key").isZero();
        assertThat(quests.find(player.id(), 962).orElseThrow().completedObjectives()).isEmpty();

        gifts.giveItem(player.id(), FEATHER, 1, false);
        quests.mapEntered(player.id(), OTHER_MAP);
        assertThat(carried(WHEAT)).isEqualTo(1);
        assertThat(carried(FEATHER)).as("key left there").isZero();
        assertThat(quests.find(player.id(), 962).orElseThrow().completedObjectives()).containsExactly(9631);

        inventories.take(player.id(), WHEAT, 1);
        quests.mapEntered(player.id(), OTHER_MAP);
        assertThat(carried(WHEAT)).as("lost").isEqualTo(1);
    }

    private void saveQuestWithAChoice() {
        questData.save(new Quest(920, List.of(
                new QuestStep(921, List.of(new QuestObjective(9211, ObjectiveType.DISCOVER_MAP, 0, WHEAT, 0, 1,
                        Set.of(OTHER_MAP), 0)), QuestReward.NONE, true),
                new QuestStep(922, List.of(QuestObjective.talkTo(9221, PIOU_NPC)), QuestReward.NONE))));
    }

    @Test
    void anEscortEndsWhereItsProtegeWantsToGo() {
        questData.save(new Quest(940, List.of(new QuestStep(941, List.of(new QuestObjective(9411,
                ObjectiveType.ESCORT, 0, WHEAT, 0, 1, Set.of(OTHER_MAP), 0)), QuestReward.NONE))));
        quests.start(player.id(), 940);

        quests.mapEntered(player.id(), OTHER_MAP);
        assertThat(quests.find(player.id(), 940).orElseThrow().finished()).as("alone").isFalse();

        gifts.giveItem(player.id(), WHEAT, 1, false);
        quests.mapEntered(player.id(), OTHER_MAP);
        assertThat(quests.find(player.id(), 940).orElseThrow().finished()).isTrue();
        assertThat(carried(WHEAT)).as("the protege stays").isEqualTo(1);
    }

    @Test
    void aFightMayOnlyCountOnTheMapItNames() {
        questData.save(new Quest(950, List.of(new QuestStep(951, List.of(
                new QuestObjective(9511, ObjectiveType.DEFEAT_IN_ONE_FIGHT, 0, 0, TOFU, 1, Set.of(OTHER_MAP), 0),
                new QuestObjective(9512, ObjectiveType.DEFEAT_IN_ONE_FIGHT, 0, 0, TOFU, 1, Set.of(MAP), 0)),
                QuestReward.NONE))));
        quests.start(player.id(), 950);

        quests.monstersDefeated(player.id(), Map.of(TOFU, 1));

        assertThat(quests.find(player.id(), 950).orElseThrow().completedObjectives()).containsExactly(9512);
    }

    @Test
    void someFightsAreMeantToBeLost() {
        questData.save(new Quest(930, List.of(new QuestStep(931, List.of(
                new QuestObjective(9311, ObjectiveType.LOSE_FIGHT, 0, 0, TOFU, 1)), QuestReward.NONE))));
        quests.start(player.id(), 930);

        quests.monstersDefeated(player.id(), Map.of(TOFU, 1));
        quests.lostAgainst(player.id(), Set.of(WHEAT));
        assertThat(quests.find(player.id(), 930).orElseThrow().finished()).isFalse();

        quests.lostAgainst(player.id(), Set.of(TOFU));
        assertThat(quests.find(player.id(), 930).orElseThrow().finished()).isTrue();
    }

    @Test
    void aGreetingCanBeKeptForSomePlayers() {
        ItemConditions bontarians = ItemConditions.parse("Ps=1");
        questData.greet(TRAINER_NPC, new QuestGreeting(900, QuestGreeting.When.AVAILABLE, 3706,
                new QuestGreeting.Audience(0, 0, 0, 0, 0, 0, bontarians)));

        quests.checkConditionsWith((visitor, asked) -> !asked.equals(bontarians));
        assertThat(quests.greetingFor(player.id(), TRAINER_NPC, MAP)).isEmpty();

        quests.checkConditionsWith((visitor, asked) -> asked.equals(bontarians));
        assertThat(quests.greetingFor(player.id(), TRAINER_NPC, MAP)).hasValue(3706);
    }

    @Test
    void npcsWithoutQuestDialogsValidateTheVisitsAndTakeTheItemsWhenSpokenTo() {
        quests.start(player.id(), 910);

        // Piou n'est attendu qu'à la deuxième étape ; il garde son accueil de la quête 184.
        assertThat(talk.startDialog(player.id(), actorOf(PIOU_NPC))).isInstanceOfSatisfying(
                DialogStep.Question.class, question -> assertThat(question.questionId()).isEqualTo(3710));
        talk.leaveDialog(player.id());
        assertThat(quests.find(player.id(), 910)).contains(new QuestProgress(910, 911, Set.of(), false));

        // Sans le blé, seule la visite est validée.
        talk.startDialog(player.id(), actorOf(WELCOME_NPC));
        talk.leaveDialog(player.id());
        assertThat(quests.find(player.id(), 910)).contains(new QuestProgress(910, 911, Set.of(9111), false));

        gifts.giveItem(player.id(), WHEAT, 3, false);
        talk.startDialog(player.id(), actorOf(WELCOME_NPC));
        talk.leaveDialog(player.id());
        assertThat(carried(WHEAT)).isEqualTo(1);
        assertThat(quests.find(player.id(), 910)).contains(new QuestProgress(910, 912, Set.of(), false));

        talk.startDialog(player.id(), actorOf(PIOU_NPC));
        assertThat(quests.find(player.id(), 910).orElseThrow().finished()).isTrue();
        assertThat(characters.findById(player.id()).orElseThrow().kamas()).isEqualTo(new Kamas(15));
    }

    private static MonsterLoot.Drop deserved(int itemTemplateId, boolean judgement) {
        return new MonsterLoot.Drop(itemTemplateId, 100, 0, 0, new DropCondition.Deserved(player -> judgement), Set.of());
    }

    @Test
    void personalDropsAskForTheQuestTheItemOrTheHuntingSkill() {
        InMemoryCharacterJobRepository trades = new InMemoryCharacterJobRepository();
        DropConditions conditions = new DropConditions(
                new Jobs(new InMemoryJobCatalog(), trades, presence, inventories, 1), quests, inventories);
        MonsterLoot.Drop head = new MonsterLoot.Drop(FEATHER, 100, 0, 1, new DropCondition.OngoingQuest(900), Set.of());
        MonsterLoot.Drop proof = new MonsterLoot.Drop(FEATHER, 100, 0, 1, new DropCondition.CarriedItem(WHEAT), Set.of());
        MonsterLoot.Drop mask = new MonsterLoot.Drop(WHEAT, 100, 0, 1, new DropCondition.FirstCopy(), Set.of());
        MonsterLoot.Drop meat = new MonsterLoot.Drop(FLAX, 60, 0, 1, new DropCondition.HunterLevel(10), Set.of());

        assertThat(conditions.areMetBy(player.id(), head)).isFalse();
        quests.start(player.id(), 900);
        assertThat(conditions.areMetBy(player.id(), head)).isTrue();

        assertThat(conditions.areMetBy(player.id(), proof)).isFalse();
        assertThat(conditions.areMetBy(player.id(), mask)).isTrue();
        gifts.giveItem(player.id(), WHEAT, 1, false);
        assertThat(conditions.areMetBy(player.id(), proof)).isTrue();
        assertThat(conditions.areMetBy(player.id(), mask)).isFalse();
        assertThat(conditions.areMetBy(player.id(), deserved(FLAX, true))).isTrue();
        assertThat(conditions.areMetBy(player.id(), deserved(FLAX, false))).isFalse();
        assertThat(conditions.areMetBy(player.id(), deserved(WHEAT, true))).as("one copy is enough").isFalse();

        trades.save(player.id(), new CharacterJob(41, 10, 0, JobOptions.DEFAULT));
        assertThat(conditions.areMetBy(player.id(), meat)).as("a hunter without a hunting weapon").isFalse();
        ItemTemplate knife = new ItemTemplate(1934, "Couteau de Chasse", 5, ItemSuperType.WEAPON, 1, 1, 10,
                List.of(ItemEffect.fixed(795, 1)));
        inventories.give(player.id(), knife, 1, knife.effects());
        Inventory bag = inventories.of(player.id());
        Item carried = bag.items().stream().filter(item -> item.template().id() == 1934).findFirst().orElseThrow();
        Inventory.MoveResult.Moved worn = (Inventory.MoveResult.Moved) bag.move(carried.id(),
                Optional.of(EquipmentSlot.WEAPON), new Level(1));
        inventories.apply(player.id(), bag, worn.changes());
        assertThat(conditions.areMetBy(player.id(), meat)).isTrue();
        trades.save(player.id(), new CharacterJob(41, 9, 0, JobOptions.DEFAULT));
        assertThat(conditions.areMetBy(player.id(), meat)).as("not skilled enough").isFalse();
    }

    @Test
    void anObjectiveOfAnotherBreedIsNeitherShownNorAwaited() {
        int iop = Breed.IOP.id();
        int cra = Breed.CRA.id();
        questData.save(new Quest(172, List.of(new QuestStep(329, List.of(
                        new QuestObjective(701, ObjectiveType.DEFEAT_IN_ONE_FIGHT, 0, 0, TOFU, 1, Set.of(), cra),
                        new QuestObjective(705, ObjectiveType.DEFEAT_IN_ONE_FIGHT, 0, 0, 973, 1, Set.of(), iop)),
                        QuestReward.NONE))))
                .greet(TRAINER_NPC, greeting(172, QuestGreeting.When.AVAILABLE, 3536, 0, cra, 0, 0, 0))
                .greet(TRAINER_NPC, greeting(172, QuestGreeting.When.AVAILABLE, 3540, 0, iop, 0, 0, 0));
        assertThat(quests.greetingFor(player.id(), TRAINER_NPC, MAP)).hasValue(3540);

        quests.start(player.id(), 172);

        assertThat(quests.page(player.id(), 172).orElseThrow().objectives())
                .containsExactly(new QuestJournalPage.Objective(705, false));
        quests.monstersDefeated(player.id(), Map.of(973, 1));
        assertThat(quests.find(player.id(), 172).orElseThrow().finished()).isTrue();
    }

    @Test
    void aGreetingMayDependOnTheStepTheLevelTheItemAndTheMap() {
        questData.greet(TRAINER_NPC, greeting(900, QuestGreeting.When.ONGOING, 1, 902, 0, 0, 0, 0))
                .greet(TRAINER_NPC, greeting(900, QuestGreeting.When.ONGOING, 2, 0, 0, 2, 0, 0))
                .greet(TRAINER_NPC, greeting(900, QuestGreeting.When.ONGOING, 3, 0, 0, 0, FEATHER, 0))
                .greet(TRAINER_NPC, greeting(900, QuestGreeting.When.ONGOING, 4, 0, 0, 0, 0, OTHER_MAP));
        quests.start(player.id(), 900);

        // Première étape, niveau 1, sans plume : seul l'accueil de l'autre carte convient.
        assertThat(quests.greetingFor(player.id(), TRAINER_NPC, MAP)).isEmpty();
        assertThat(quests.greetingFor(player.id(), TRAINER_NPC, OTHER_MAP)).hasValue(4);
        gifts.giveItem(player.id(), FEATHER, 1, false);
        assertThat(quests.greetingFor(player.id(), TRAINER_NPC, OTHER_MAP)).hasValue(3);
        progressions.changeLevel(player.id(), new Level(2));
        assertThat(quests.greetingFor(player.id(), TRAINER_NPC, MAP)).hasValue(2);
        quests.mapEntered(player.id(), OTHER_MAP);
        quests.monstersDefeated(player.id(), Map.of(TOFU, 2));
        assertThat(quests.greetingFor(player.id(), TRAINER_NPC, MAP)).hasValue(1);
    }

    @Test
    void anNpcMayOfferAQuestOnlyOnceAnotherIsFinished() {
        questData.save(new Quest(930, List.of(new QuestStep(931,
                List.of(QuestObjective.talkTo(9311, PIOU_NPC)), QuestReward.NONE))));
        questData.greet(TRAINER_NPC, new QuestGreeting(900, QuestGreeting.When.AVAILABLE, 1,
                new QuestGreeting.Audience(0, 0, 0, 0, 0, 930)));

        assertThat(quests.greetingFor(player.id(), TRAINER_NPC, MAP)).isEmpty();
        quests.start(player.id(), 930);
        assertThat(quests.greetingFor(player.id(), TRAINER_NPC, MAP)).isEmpty();
        quests.greetingFor(player.id(), PIOU_NPC, MAP);
        assertThat(quests.greetingFor(player.id(), TRAINER_NPC, MAP)).hasValue(1);
    }

    @Test
    void anNpcCongratulatesOnlyTheVisitHeWasWaitingFor() {
        questData.greet(WELCOME_NPC, new QuestGreeting(910, QuestGreeting.When.VISITED, 3674));
        quests.start(player.id(), 910);

        assertThat(quests.greetingFor(player.id(), WELCOME_NPC, MAP)).hasValue(3706);
        questData.greet(TRAINER_NPC, new QuestGreeting(920, QuestGreeting.When.VISITED, 3674))
                .save(new Quest(920, List.of(new QuestStep(921, List.of(QuestObjective.talkTo(9211, TRAINER_NPC),
                        QuestObjective.talkTo(9212, PIOU_NPC)), QuestReward.NONE))));
        quests.start(player.id(), 920);

        assertThat(quests.greetingFor(player.id(), TRAINER_NPC, MAP)).hasValue(3674);
        assertThat(quests.greetingFor(player.id(), TRAINER_NPC, MAP)).isEmpty();
    }

    @Test
    void anyMapOfTheAreaFulfilsADiscovery() {
        questData.save(new Quest(3, List.of(new QuestStep(3, List.of(new QuestObjective(284,
                ObjectiveType.DISCOVER_AREA, 0, 0, 0, 1, Set.of(MAP, OTHER_MAP), 0)), QuestReward.NONE))));
        quests.start(player.id(), 3);

        quests.mapEntered(player.id(), 1);
        assertThat(quests.find(player.id(), 3).orElseThrow().finished()).isFalse();
        quests.mapEntered(player.id(), OTHER_MAP);
        assertThat(quests.find(player.id(), 3).orElseThrow().finished()).isTrue();
    }

    @Test
    void anAnswerMayOfferTheNextQuestAndCallAMonster() {
        npcs.saveQuestions(List.of(question(3706, 3207, 3335)));
        npcs.saveAnswers(List.of(new NpcAnswer(3207, List.of(new AnswerAction.StartNextQuest(List.of(900, 910)))),
                new NpcAnswer(3335, List.of(new AnswerAction.StartFight(1002, 2)))));

        for (int expected : List.of(900, 910)) {
            talk.startDialog(player.id(), actorOf(WELCOME_NPC));
            assertThat(talk.answer(player.id(), 3706, 3207)).isEqualTo(new DialogStep.Ended());
            assertThat(quests.ongoingQuestIds(player.id())).contains(expected);
        }

        talk.startDialog(player.id(), actorOf(WELCOME_NPC));
        assertThat(talk.answer(player.id(), 3706, 3335))
                .isEqualTo(new DialogStep.FightRequested(List.of(new SummonedMonster(1002, 2))));
    }

    @Test
    void aDailyQuestIsOfferedAgainOnceTheDelayIsOverAndPaysByLevel() {
        TestClock clock = new TestClock();
        Quests daily = new Quests(questData, saved, presence, progressions, gifts, inventories, spellbooks, clock);
        questData.save(new Quest(920, List.of(new QuestStep(921, List.of(QuestObjective.defeat(9211, TOFU, 1)),
                        new QuestReward(0, 0, List.of(), List.of(), List.of(new QuestReward.ByLevel(1, 0, 40),
                                new QuestReward.ByLevel(50, 0, 900))))), Optional.of(Duration.ofHours(23))))
                .greet(TRAINER_NPC, new QuestGreeting(920, QuestGreeting.When.AVAILABLE, 3710))
                .greet(TRAINER_NPC, new QuestGreeting(920, QuestGreeting.When.FINISHED, 3711));

        assertThat(daily.start(player.id(), 920)).isTrue();
        assertThat(daily.start(player.id(), 920)).as("already ongoing").isFalse();
        daily.monstersDefeated(player.id(), Map.of(TOFU, 1));
        assertThat(inventories.kamasOf(player.id())).contains(new Kamas(40));

        clock.advance(Duration.ofHours(22));
        assertThat(daily.greetingFor(player.id(), TRAINER_NPC, MAP)).hasValue(3711);
        assertThat(daily.start(player.id(), 920)).as("too early").isFalse();

        clock.advance(Duration.ofHours(1));
        assertThat(daily.greetingFor(player.id(), TRAINER_NPC, MAP)).hasValue(3710);
        assertThat(daily.start(player.id(), 920)).isTrue();
        daily.monstersDefeated(player.id(), Map.of(TOFU, 1));
        assertThat(inventories.kamasOf(player.id())).contains(new Kamas(80));
    }

    @Test
    void aDuelIsWonAgainstAPlayerOrTheOpponentTheNpcOffers() {
        QuestObjective duel = new QuestObjective(9211, ObjectiveType.DUEL_PLAYER, 0, 0, TOFU, 1);
        questData.save(new Quest(920, List.of(new QuestStep(921, List.of(duel), new QuestReward(0, 0, List.of(),
                List.of()))), Optional.of(Duration.ZERO)));

        quests.start(player.id(), 920);
        quests.duelWon(player.id());
        assertThat(quests.find(player.id(), 920)).get().matches(QuestProgress::finished);

        quests.start(player.id(), 920);
        quests.monstersDefeated(player.id(), Map.of(TOFU, 1));
        assertThat(quests.find(player.id(), 920)).get().matches(QuestProgress::finished);
    }

    @Test
    void aQuestForOneJobIsOnlyOfferedToThoseWhoPractiseIt() {
        List<QuestStep> work = List.of(new QuestStep(921, List.of(QuestObjective.defeat(9211, TOFU, 1)),
                new QuestReward(0, 0, List.of(), List.of())));
        questData.save(new Quest(920, work, 28, Optional.empty()))
                .greet(TRAINER_NPC, new QuestGreeting(920, QuestGreeting.When.AVAILABLE, 3710));

        quests.checkJobsWith((characterId, jobId) -> jobId == 36);
        assertThat(quests.greetingFor(player.id(), TRAINER_NPC, MAP)).isEmpty();
        quests.startNext(player.id(), List.of(920));
        assertThat(quests.find(player.id(), 920)).isEmpty();

        quests.checkJobsWith((characterId, jobId) -> jobId == 28);
        assertThat(quests.greetingFor(player.id(), TRAINER_NPC, MAP)).hasValue(3710);
        quests.startNext(player.id(), List.of(920));
        assertThat(quests.find(player.id(), 920)).isPresent();
    }

    @Test
    void gameMastersStartListAndEraseQuests() {
        assertThat(console.execute(player.id(), "QUEST 184").lines()).singleElement()
                .extracting(ConsoleLine::level).isEqualTo(ConsoleReply.Level.SUCCESS);
        assertThat(console.execute(player.id(), "QUEST 184").lines()).singleElement()
                .extracting(ConsoleLine::level).isEqualTo(ConsoleReply.Level.ERROR);
        assertThat(console.execute(player.id(), "QUEST 5").lines()).singleElement()
                .extracting(ConsoleLine::level).isEqualTo(ConsoleReply.Level.ERROR);
        assertThat(console.execute(player.id(), "QUESTS").lines()).extracting(ConsoleLine::text)
                .containsExactly("Quêtes de Aventurier :", "  quête 184 : étape 349, objectifs remplis aucun");

        assertThat(console.execute(player.id(), "UNQUEST 184").lines()).singleElement()
                .extracting(ConsoleLine::level).isEqualTo(ConsoleReply.Level.SUCCESS);
        assertThat(quests.journal(player.id())).isEmpty();
        assertThat(talk.startDialog(player.id(), actorOf(PIOU_NPC))).isInstanceOfSatisfying(
                DialogStep.Question.class, question -> assertThat(question.questionId()).isEqualTo(3710));
    }

    private int actorOf(int templateId) {
        return populations.of(maps.findById(MAP).orElseThrow()).npcs().stream()
                .filter(npc -> npc.template().id() == templateId)
                .mapToInt(Npc::actorId)
                .findFirst().orElseThrow();
    }

    @Test
    void soulsAreHandedOverAsTheyCome() {
        questData.save(new Quest(920, List.of(new QuestStep(921, List.of(soulsFor(9211, WHITE_GOBBALL, 1),
                soulsFor(9212, BLACK_GOBBALL, 2)), QuestReward.NONE))));
        quests.start(player.id(), 920);
        giveSoulStone(WHITE_GOBBALL, BLACK_GOBBALL);

        quests.handOverSouls(player.id(), PIOU_NPC);
        assertThat(carried(SOUL_STONE)).as("not for him").isEqualTo(1);
        quests.handOverSouls(player.id(), WELCOME_NPC);
        assertThat(carried(SOUL_STONE)).isZero();
        assertThat(quests.find(player.id(), 920).orElseThrow().completedObjectives()).containsExactly(9211);

        giveSoulStone(BLACK_GOBBALL);
        quests.handOverSouls(player.id(), WELCOME_NPC);
        assertThat(carried(SOUL_STONE)).as("the second black one is missing").isEqualTo(1);

        giveSoulStone(BLACK_GOBBALL);
        quests.handOverSouls(player.id(), WELCOME_NPC);
        assertThat(carried(SOUL_STONE)).isZero();
        assertThat(quests.find(player.id(), 920).orElseThrow().finished()).isTrue();
    }

    private static final int SOUL_STONE = 7010;
    private static final int WHITE_GOBBALL = 134;
    private static final int BLACK_GOBBALL = 149;

    private static QuestObjective soulsFor(int id, int monster, int quantity) {
        return new QuestObjective(id, ObjectiveType.BRING_SOULS, WELCOME_NPC, 0, monster, quantity);
    }

    private void giveSoulStone(int... monsters) {
        ItemTemplate stone = new ItemTemplate(SOUL_STONE, "Pierre d'âme pleine", 85, ItemSuperType.OTHER, 1, 1, 1, List.of());
        inventories.give(player.id(), stone, 1, SoulStone.effectsOf(
                Arrays.stream(monsters).mapToObj(monster -> new SoulStone.Soul(monster, 30)).toList()));
    }

    private int carried(int templateId) {
        return inventories.of(player.id()).items().stream()
                .filter(item -> item.template().id() == templateId)
                .mapToInt(Item::quantity)
                .sum();
    }

    private static QuestGreeting greeting(int questId, QuestGreeting.When when, int questionId, int stepId,
                                          int breedId, int minLevel, int itemTemplateId, int mapId) {
        return new QuestGreeting(questId, when, questionId,
                new QuestGreeting.Audience(stepId, breedId, minLevel, itemTemplateId, mapId, 0));
    }

    private static NpcQuestion question(int id, Integer... answers) {
        return new NpcQuestion(id, List.of(), List.of(answers));
    }

    private static ItemTemplate resource(int id, String name) {
        return new ItemTemplate(id, name, 48, ItemSuperType.RESOURCE, 1, 1, 10, List.of());
    }

    private static GameMap map(int id) {
        return new GameMap(id, "v", "", 15, 17, new MapCoordinates(0, -3, 440), "HhGaeaaaaa".repeat(479));
    }
}
