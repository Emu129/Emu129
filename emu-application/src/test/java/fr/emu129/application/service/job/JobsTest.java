package fr.emu129.application.service.job;

import static fr.emu129.application.fake.InMemoryJobCatalog.DAGGER_SMITH;
import static fr.emu129.application.fake.InMemoryJobCatalog.DAGGER_SMITHMAGUS;
import static fr.emu129.application.fake.InMemoryJobCatalog.FARMER;
import static fr.emu129.application.fake.InMemoryJobCatalog.FISHERMAN;
import static fr.emu129.application.fake.InMemoryJobCatalog.LUMBERJACK;
import static fr.emu129.application.fake.InMemoryJobCatalog.MINER;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedBreeds;
import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryBankRepository;
import fr.emu129.application.fake.InMemoryCharacterJobRepository;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryCombatData;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryItemTemplates;
import fr.emu129.application.fake.InMemoryJobCatalog;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryMonsterRepository;
import fr.emu129.application.fake.InMemoryMountRepository;
import fr.emu129.application.fake.InMemoryNpcRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemorySpellbookRepository;
import fr.emu129.application.fake.InMemoryTeleporters;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.admin.ConsoleReply.ConsoleLine;
import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.in.character.SelectedCharacter;
import fr.emu129.application.port.in.npc.DialogStep;
import fr.emu129.application.port.out.ItemNotification;
import fr.emu129.application.port.out.JobNotification;
import fr.emu129.application.service.admin.AdminConsoleService;
import fr.emu129.application.service.admin.CombatCommands;
import fr.emu129.application.service.admin.ConsoleCommandRegistry;
import fr.emu129.application.service.admin.FightCommands;
import fr.emu129.application.service.admin.GiftCommands;
import fr.emu129.application.service.admin.JobCommands;
import fr.emu129.application.service.admin.LevelCommands;
import fr.emu129.application.service.admin.MapCommands;
import fr.emu129.application.service.admin.TravelCommands;
import fr.emu129.application.service.character.Energies;
import fr.emu129.application.service.character.Lives;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.character.SelectCharacterService;
import fr.emu129.application.service.character.Spellbooks;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.game.TeleportService;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.npc.TalkToNpcService;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.job.CharacterJob;
import fr.emu129.domain.job.CharacterJobs;
import fr.emu129.domain.job.JobOptions;
import fr.emu129.domain.job.JobProgress;
import fr.emu129.domain.npc.AnswerAction;
import fr.emu129.domain.npc.NpcAnswer;
import fr.emu129.domain.npc.NpcQuestion;
import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.npc.NpcTemplate;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPopulator;
import fr.emu129.domain.world.Orientation;

/** Apprendre un métier chez son maître ou par la console, le voir dans son livre, monter de niveau. */
class JobsTest {

    private static final int MAP = 7411;
    private static final int MASTER_GREETING = 344;
    private static final int LEARN_ANSWER = 280;
    /** « Désolé, je ne peux pas vous apprendre ce métier… » */
    private static final int REFUSAL = 336;

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final Lives lives = new Lives(characters, presence, new TestClock());
    private final RecordingEventPublisher events = new RecordingEventPublisher();
    private final InMemoryInventoryRepository inventoryRepository = new InMemoryInventoryRepository();
    private final InMemoryCharacterJobRepository jobRepository = new InMemoryCharacterJobRepository();
    private final InMemoryJobCatalog catalog = new InMemoryJobCatalog();
    private final Inventories inventories = new Inventories(inventoryRepository, characters, presence,
            new FixedExperience(), lives, new InMemoryMountRepository(), jobRepository);
    private final Jobs jobs = new Jobs(catalog, jobRepository, presence, inventories, 2);
    private final EnterGameService enterGame = new EnterGameService(maps, inventories, presence, events, characters,
            new MapPosition(MAP, 311));
    private final InMemoryNpcRepository npcs = new InMemoryNpcRepository();
    private final MapPopulations populations = new MapPopulations(npcs, new InMemoryMonsterRepository(),
            new InMemoryTeleporters(), new MapPopulator(new SplittableRandom(1)));
    private final TeleportService teleport = new TeleportService(presence, maps, characters, events);
    private final InMemoryItemTemplates templates = new InMemoryItemTemplates();
    private final Gifts gifts = new Gifts(templates, inventories, new SplittableRandom(1));
    private final TalkToNpcService talk = new TalkToNpcService(presence, maps, populations, npcs, teleport, gifts,
            new InMemoryBankRepository(), Optional.of(jobs));
    private final Spellbooks spellbooks = new Spellbooks(new InMemorySpellbookRepository(), new FixedBreeds());
    private final Progressions progressions = new Progressions(characters, presence, new FixedExperience(),
            spellbooks, inventories);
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
            new JobCommands(jobs, progressions))));
    private final RecordingConnection connection = new RecordingConnection();
    private final PlayerCharacter player;

    JobsTest() {
        maps.saveAll(List.of(new GameMap(MAP, "v", "", 15, 17, new MapCoordinates(4, -19, 440),
                "HhGaeaaaaa".repeat(479))));
        npcs.saveTemplates(List.of(new NpcTemplate(100, "Maître bûcheron", 9048, 100, 100, 0, -1, -1, -1,
                "0,0,0,0", -1, 0, MASTER_GREETING)));
        npcs.saveSpawns(List.of(new NpcSpawn(100, new MapPosition(MAP, 200), Orientation.SOUTH_WEST)));
        npcs.saveQuestions(List.of(new NpcQuestion(MASTER_GREETING, List.of(), List.of(LEARN_ANSWER)),
                new NpcQuestion(REFUSAL, List.of(), List.of())));
        npcs.saveAnswers(List.of(new NpcAnswer(LEARN_ANSWER, List.of(new AnswerAction.LearnJob(LUMBERJACK),
                new AnswerAction.EndDialog()))));
        player = characters.add(new CharacterDraft(new AccountId(1), new CharacterName("Bucheron"), Breed.IOP,
                Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(MAP, 100)));
        enterGame.enterGame(player, connection, true);
        connection.received().clear();
    }

    @Test
    void theMasterTeachesHisJob() {
        talk.startDialog(player.id(), -1);

        assertThat(talk.answer(player.id(), MASTER_GREETING, LEARN_ANSWER)).isEqualTo(new DialogStep.Ended());
        assertThat(jobs.of(player.id()).all()).containsExactly(CharacterJob.learned(LUMBERJACK));
        assertThat(connection.received()).contains(new JobNotification.JobLearned(LUMBERJACK),
                new ItemNotification.PodsChanged(0, 1005));
        assertThat(connection.received()).filteredOn(JobNotification.JobsShown.class::isInstance)
                .singleElement().satisfies(shown -> {
                    List<JobProgress> book = ((JobNotification.JobsShown) shown).jobs();
                    assertThat(book).singleElement().satisfies(progress -> {
                        assertThat(progress.ceiling()).isEqualTo(100);
                        // La coupe du châtaignier attend le niveau 10.
                        assertThat(progress.skills()).extracting(skill -> skill.skillId()).containsExactly(6, 101);
                    });
                });
    }

    @Test
    void theMasterRefusesWhenTheOtherJobsAreTooLow() {
        jobs.learn(player.id(), MINER);
        talk.startDialog(player.id(), -1);

        DialogStep step = talk.answer(player.id(), MASTER_GREETING, LEARN_ANSWER);

        assertThat(step).isInstanceOfSatisfying(DialogStep.Question.class,
                question -> assertThat(question.questionId()).isEqualTo(REFUSAL));
        assertThat(jobs.of(player.id()).find(LUMBERJACK)).isEmpty();
        assertThat(connection.received()).contains(new JobNotification.JobLearningRefused(
                CharacterJobs.Refusal.OTHER_JOBS_TOO_LOW, LUMBERJACK));
    }

    @Test
    void experienceIsMultipliedByTheServerRateAndRaisesTheLevel() {
        jobs.learn(player.id(), LUMBERJACK);
        connection.received().clear();

        jobs.gainExperience(player.id(), LUMBERJACK, 40);
        assertThat(jobs.of(player.id()).find(LUMBERJACK)).contains(new CharacterJob(LUMBERJACK, 1, 80, JobOptions.DEFAULT));
        assertThat(connection.received()).hasOnlyElementsOfType(JobNotification.JobExperienceChanged.class);

        jobs.gainExperience(player.id(), LUMBERJACK, 500);
        assertThat(jobs.of(player.id()).find(LUMBERJACK)).contains(new CharacterJob(LUMBERJACK, 11, 1080, JobOptions.DEFAULT));
        assertThat(connection.received()).contains(new JobNotification.JobLevelReached(LUMBERJACK, 11),
                new ItemNotification.PodsChanged(0, 1055));
        assertThat(jobs.gainExperience(player.id(), MINER, 10)).isEmpty();
    }

    @Test
    void gameMastersTeachJobsAtAnyLevelWithinTheRules() {
        assertThat(console.execute(player.id(), "JOB bucheron 30").lines()).singleElement()
                .extracting(ConsoleLine::level).isEqualTo(ConsoleReply.Level.SUCCESS);
        assertThat(console.execute(player.id(), "JOB 24").lines()).singleElement()
                .extracting(ConsoleLine::level).isEqualTo(ConsoleReply.Level.SUCCESS);
        assertThat(console.execute(player.id(), "JOB forgemage_de_dagues").lines()).singleElement()
                .extracting(ConsoleLine::level).isEqualTo(ConsoleReply.Level.ERROR);
        console.execute(player.id(), "JOB " + MINER + " 30");
        console.execute(player.id(), "JOB " + DAGGER_SMITH + " 65");
        console.execute(player.id(), "JOB " + DAGGER_SMITHMAGUS);
        assertThat(console.execute(player.id(), "JOB " + FARMER).lines()).as("a fourth base job").singleElement()
                .extracting(ConsoleLine::level).isEqualTo(ConsoleReply.Level.SUCCESS);

        assertThat(jobs.of(player.id()).all()).extracting(CharacterJob::jobId)
                .containsExactly(LUMBERJACK, MINER, DAGGER_SMITH, DAGGER_SMITHMAGUS, FARMER);
        assertThat(jobs.of(player.id()).find(LUMBERJACK).orElseThrow().experience()).isEqualTo(2900);
        assertThat(console.execute(player.id(), "JOBS").lines()).hasSize(6);
    }

    @Test
    void forgottenJobsLeaveTheBook() {
        console.execute(player.id(), "JOB " + FISHERMAN + " 20");
        connection.received().clear();

        assertThat(console.execute(player.id(), "UNJOB pecheur").lines()).singleElement()
                .extracting(ConsoleLine::level).isEqualTo(ConsoleReply.Level.SUCCESS);
        assertThat(jobs.of(player.id()).isEmpty()).isTrue();
        assertThat(connection.received()).contains(new JobNotification.JobForgotten(FISHERMAN),
                new ItemNotification.PodsChanged(0, 1000));
    }

    @Test
    void gameMastersRaiseEveryJobAtOnceAndKeepTheLevelOfKnownJobs() {
        console.execute(player.id(), "JOB bucheron 30");
        console.execute(player.id(), "JOB mineur 30");

        assertThat(level(console.execute(player.id(), "JOBUP"))).isEqualTo(ConsoleReply.Level.SUCCESS);
        assertThat(jobs.of(player.id()).all()).extracting(CharacterJob::level).containsExactly(100, 100);
        assertThat(level(console.execute(player.id(), "JOBUP 50 Bucheron"))).isEqualTo(ConsoleReply.Level.SUCCESS);
        assertThat(jobs.of(player.id()).all()).extracting(CharacterJob::level).containsExactly(50, 50);

        assertThat(level(console.execute(player.id(), "JOB bucheron"))).isEqualTo(ConsoleReply.Level.ERROR);
        assertThat(jobs.of(player.id()).find(LUMBERJACK).orElseThrow().level()).isEqualTo(50);
        assertThat(level(console.execute(player.id(), "JOB bucheron MAX"))).isEqualTo(ConsoleReply.Level.SUCCESS);
        assertThat(jobs.of(player.id()).find(LUMBERJACK).orElseThrow().level()).isEqualTo(100);
        assertThat(level(console.execute(player.id(), "JOBUP 101"))).isEqualTo(ConsoleReply.Level.ERROR);
        assertThat(level(console.execute(player.id(), "JOBUP 100 Inconnu"))).isEqualTo(ConsoleReply.Level.ERROR);
    }

    @Test
    void gameMastersGiveJobExperienceWithoutTheServerRate() {
        console.execute(player.id(), "JOB bucheron");
        connection.received().clear();

        assertThat(level(console.execute(player.id(), "JOBXP bucheron 250"))).isEqualTo(ConsoleReply.Level.SUCCESS);
        assertThat(jobs.of(player.id()).find(LUMBERJACK)).contains(new CharacterJob(LUMBERJACK, 3, 250, JobOptions.DEFAULT));
        assertThat(connection.received()).contains(new JobNotification.JobLevelReached(LUMBERJACK, 3));
        assertThat(level(console.execute(player.id(), "JOBXP mineur 10"))).isEqualTo(ConsoleReply.Level.ERROR);
        assertThat(level(console.execute(player.id(), "JOBXP bucheron -5"))).isEqualTo(ConsoleReply.Level.ERROR);
    }

    @Test
    void gameMastersForgetEveryJobAtOnce() {
        console.execute(player.id(), "JOB bucheron 30");
        console.execute(player.id(), "JOB pecheur 30");
        connection.received().clear();

        assertThat(level(console.execute(player.id(), "UNJOB TOUS"))).isEqualTo(ConsoleReply.Level.SUCCESS);
        assertThat(jobs.of(player.id()).isEmpty()).isTrue();
        assertThat(connection.received()).contains(new JobNotification.JobForgotten(LUMBERJACK),
                new JobNotification.JobForgotten(FISHERMAN));
        assertThat(level(console.execute(player.id(), "UNJOB TOUS"))).isEqualTo(ConsoleReply.Level.ERROR);
    }

    @Test
    void theSelectedCharacterCarriesItsJobBookAndPods() {
        jobs.setLevel(player.id(), LUMBERJACK, 10);

        SelectedCharacter selected = new SelectCharacterService(characters, inventoryRepository, inventories,
                events, spellbooks, Optional.of(jobs)).selectCharacter(new AccountId(1), player.id()).orElseThrow();

        assertThat(selected.characteristics().maxPods()).isEqualTo(1050);
        assertThat(selected.jobs()).singleElement().satisfies(progress -> {
            assertThat(progress.job().level()).isEqualTo(10);
            assertThat(progress.skills()).extracting(skill -> skill.skillId()).containsExactly(6, 39, 101);
            assertThat(progress.craftSlots()).isEqualTo(3);
        });
    }

    private static ConsoleReply.Level level(ConsoleReply reply) {
        assertThat(reply.lines()).hasSize(1);
        return reply.lines().getFirst().level();
    }
}
