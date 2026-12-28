package fr.emu129.application.service.admin;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedBreeds;
import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryCharacterJobRepository;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryJobCatalog;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryMountRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemorySpellbookRepository;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.character.Lives;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.character.Spellbooks;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.job.Jobs;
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
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;

/** Les commandes de la console sur les métiers : apprendre, monter, donner de l'expérience, oublier, consulter. */
class JobCommandsTest {

    private static final int MAP = 7411;
    private static final String RANGE = "ERROR Le niveau d'un métier va de 1 à 100.";
    private static final String NOBODY = "ERROR Aucun personnage nommé Personne.";

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final InMemoryCharacterJobRepository jobRepository = new InMemoryCharacterJobRepository();
    private final Inventories inventories = new Inventories(new InMemoryInventoryRepository(), characters, presence,
            new FixedExperience(), new Lives(characters, presence, new TestClock()), new InMemoryMountRepository(),
            jobRepository);
    private final Jobs jobs = new Jobs(new InMemoryJobCatalog(), jobRepository, presence, inventories, 2);
    private final Progressions progressions = new Progressions(characters, presence, new FixedExperience(),
            new Spellbooks(new InMemorySpellbookRepository(), new FixedBreeds()), inventories);
    private final JobCommands commands = new JobCommands(jobs, progressions);
    private final PlayerCharacter master = character("Gardien", 1);
    private final PlayerCharacter absent = character("Absent", 2);
    private final OnlinePlayer admin;

    JobCommandsTest() {
        maps.saveAll(List.of(new GameMap(MAP, "v", "", 15, 17, MapCoordinates.UNKNOWN, "HhGaeaaaaa".repeat(479))));
        new EnterGameService(maps, inventories, presence, new RecordingEventPublisher(), characters,
                new MapPosition(MAP, 311)).enterGame(master, new RecordingConnection());
        admin = presence.find(master.id()).orElseThrow();
    }

    private PlayerCharacter character(String name, long account) {
        return characters.add(new CharacterDraft(new AccountId(account), new CharacterName(name), Breed.IOP,
                Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(MAP, 100)));
    }

    private static List<String> lines(ConsoleReply reply) {
        return reply.lines().stream().map(line -> line.level() + " " + line.text()).toList();
    }

    private static String text(ConsoleReply reply) {
        assertThat(reply.lines()).hasSize(1);
        return lines(reply).getFirst();
    }

    private String job(String... arguments) {
        return text(commands.job(admin, List.of(arguments)));
    }

    private int levelOf(PlayerCharacter character, int jobId) {
        return jobs.of(character.id()).find(jobId).map(CharacterJob::level).orElse(0);
    }

    @Test
    void jobAloneListsTheJobsAndTheirBaseJob() {
        List<String> catalog = lines(commands.job(admin, List.of()));

        assertThat(catalog).hasSize(7).startsWith("SUCCESS Métiers (JOB <numéro|nom> [niveau] [personnage]) :")
                .contains("INFO 2 : Bûcheron", "INFO 28 : Paysan", "INFO 17 : Forgeur de Dagues",
                        "INFO 43 : Forgemage de Dagues (spécialisation de Forgeur de Dagues)");
    }

    @Test
    void aJobIsLearntByNumberOrByNameAtAGivenLevel() {
        assertThat(job("2")).isEqualTo("SUCCESS Gardien exerce Bûcheron au niveau 1.");
        assertThat(job("bucheron")).isEqualTo("ERROR Gardien exerce déjà Bûcheron au niveau 1. "
                + "Tape JOB <métier> <niveau> pour le changer.");
        assertThat(job("BUCH", "40")).as("the start of a name is enough")
                .isEqualTo("SUCCESS Gardien exerce Bûcheron au niveau 40.");
        assertThat(job("forgeur_de_dagues", "max", "absent"))
                .isEqualTo("SUCCESS Absent exerce Forgeur de Dagues au niveau 100.");
        assertThat(levelOf(master, InMemoryJobCatalog.LUMBERJACK)).isEqualTo(40);
        assertThat(levelOf(absent, InMemoryJobCatalog.DAGGER_SMITH)).isEqualTo(100);
        assertThat(job("Forgemage", "1", "Absent")).isEqualTo("SUCCESS Absent exerce Forgemage de Dagues au niveau 1.");
    }

    @Test
    void theRulesOfTheGameStillApply() {
        job("2", "29");

        assertThat(job("Mineur")).isEqualTo("ERROR Gardien ne peut pas apprendre Mineur : tous ses métiers doivent "
                + "être au niveau 30 (JOB <métier> 30 pour les monter).");
        assertThat(job("Forgemage")).startsWith("ERROR Gardien ne peut pas apprendre Forgemage de Dagues : ");
        job("17", "64", "Absent");
        assertThat(job("43", "1", "Absent")).isEqualTo("ERROR Absent ne peut pas apprendre Forgemage de Dagues : "
                + "son métier de base doit être au niveau 65.");
    }

    @Test
    void aJobCommandRefusesWhatItCannotRead() {
        assertThat(job("Boulanger")).isEqualTo("ERROR Aucun métier « Boulanger ». Tape JOB pour la liste.");
        assertThat(job("999")).isEqualTo("ERROR Aucun métier « 999 ». Tape JOB pour la liste.");
        assertThat(job("2", "0")).isEqualTo(RANGE);
        assertThat(job("2", "101")).isEqualTo(RANGE);
        assertThat(job("2", "100")).startsWith("SUCCESS ");
        assertThat(job("28", "1")).startsWith("SUCCESS ");
        assertThat(job("2", "5", "Personne")).isEqualTo(NOBODY);
        assertThat(job("2", "Personne")).isEqualTo(NOBODY);
        assertThat(job("2", "5", "Absent", "trop")).isEqualTo("ERROR " + JobCommands.JOB_USAGE);
        assertThat(job("2", "Absent", "trop")).isEqualTo("ERROR " + JobCommands.JOB_USAGE);
    }

    @Test
    void everyJobGoesToTheSameLevelAtOnce() {
        String usage = "ERROR " + JobCommands.JOBUP_USAGE;
        assertThat(text(commands.levelUpAll(admin, List.of())))
                .isEqualTo("ERROR Gardien n'exerce aucun métier. Tape JOB <métier> MAX pour lui en apprendre un.");
        job("2", "30");

        assertThat(text(commands.levelUpAll(admin, List.of("50"))))
                .isEqualTo("SUCCESS Gardien passe son métier au niveau 50.");
        job("28");
        assertThat(text(commands.levelUpAll(admin, List.of())))
                .isEqualTo("SUCCESS Gardien passe ses 2 métiers au niveau 100.");
        assertThat(levelOf(master, InMemoryJobCatalog.LUMBERJACK)).isEqualTo(100);
        assertThat(levelOf(master, InMemoryJobCatalog.FARMER)).isEqualTo(100);
        assertThat(text(commands.levelUpAll(admin, List.of("MAX", "Gardien")))).startsWith("SUCCESS ");

        assertThat(text(commands.levelUpAll(admin, List.of("0")))).isEqualTo(RANGE);
        assertThat(text(commands.levelUpAll(admin, List.of("101")))).isEqualTo(RANGE);
        assertThat(text(commands.levelUpAll(admin, List.of("Personne")))).isEqualTo(NOBODY);
        assertThat(text(commands.levelUpAll(admin, List.of("5", "Absent", "trop")))).isEqualTo(usage);
        assertThat(text(commands.levelUpAll(admin, List.of("Absent", "trop")))).isEqualTo(usage);
    }

    @Test
    void experienceIsGivenToAJobThatIsPractised() {
        String usage = "ERROR " + JobCommands.JOBXP_USAGE;
        job("2");

        String gained = text(commands.experience(admin, List.of("2", "10")));
        CharacterJob after = jobs.of(master.id()).find(InMemoryJobCatalog.LUMBERJACK).orElseThrow();

        assertThat(after.experience()).as("as is, without the rate of the server").isEqualTo(10);
        assertThat(gained).isEqualTo("SUCCESS Gardien gagne 10 XP en Bûcheron : niveau " + after.level() + " (10 XP).");
        assertThat(text(commands.experience(admin, List.of("Paysan", "10"))))
                .isEqualTo("ERROR Gardien n'exerce pas le métier Paysan.");
        assertThat(text(commands.experience(admin, List.of("2", "10", "Absent"))))
                .isEqualTo("ERROR Absent n'exerce pas le métier Bûcheron.");
        assertThat(text(commands.experience(admin, List.of("2", "10", "Personne")))).isEqualTo(NOBODY);
        assertThat(text(commands.experience(admin, List.of("Boulanger", "10"))))
                .isEqualTo("ERROR Aucun métier « Boulanger ». Tape JOB pour la liste.");
        assertThat(text(commands.experience(admin, List.of("2", "0")))).isEqualTo(usage + " (expérience positive)");
        assertThat(text(commands.experience(admin, List.of("2", "beaucoup"))))
                .isEqualTo(usage + " (expérience positive)");
        assertThat(text(commands.experience(admin, List.of("2")))).isEqualTo(usage);
        assertThat(text(commands.experience(admin, List.of("2", "10", "Absent", "trop")))).isEqualTo(usage);

        job("2", "99");
        assertThat(text(commands.experience(admin, List.of("2", "1")))).startsWith("SUCCESS ");
        job("2", "100");
        assertThat(text(commands.experience(admin, List.of("2", "10"))))
                .isEqualTo("ERROR Gardien est déjà au niveau 100 en Bûcheron.");
    }

    @Test
    void oneJobOrAllOfThemAreForgotten() {
        String usage = "ERROR " + JobCommands.UNJOB_USAGE;
        job("2", "30");
        job("28", "30");
        job("24", "30");

        assertThat(text(commands.forget(admin, List.of("Mineur")))).isEqualTo("SUCCESS Gardien oublie le métier Mineur.");
        assertThat(text(commands.forget(admin, List.of("Mineur"))))
                .isEqualTo("ERROR Gardien n'exerce pas le métier Mineur.");
        assertThat(text(commands.forget(admin, List.of("tous")))).isEqualTo("SUCCESS Gardien oublie ses 2 métiers.");
        assertThat(text(commands.forget(admin, List.of("ALL")))).isEqualTo("ERROR Gardien n'exerce aucun métier.");
        job("2", "1", "Absent");
        assertThat(text(commands.forget(admin, List.of("TOUS", "Absent"))))
                .isEqualTo("SUCCESS Absent oublie son métier.");
        assertThat(jobs.of(absent.id()).isEmpty()).isTrue();

        assertThat(text(commands.forget(admin, List.of()))).isEqualTo(usage);
        assertThat(text(commands.forget(admin, List.of("2", "Absent", "trop")))).isEqualTo(usage);
        assertThat(text(commands.forget(admin, List.of("Boulanger"))))
                .isEqualTo("ERROR Aucun métier « Boulanger ». Tape JOB pour la liste.");
        assertThat(text(commands.forget(admin, List.of("2", "Personne")))).isEqualTo(NOBODY);
        assertThat(text(commands.forget(admin, List.of("TOUS", "Personne")))).isEqualTo(NOBODY);
    }

    @Test
    void theJobsOfACharacterAreListedWithLevelAndExperience() {
        assertThat(lines(commands.known(admin, List.of()))).containsExactly("INFO Gardien n'exerce aucun métier.");
        job("2", "1", "Absent");
        commands.experience(admin, List.of("2", "10", "Absent"));

        assertThat(lines(commands.known(admin, List.of("Absent")))).containsExactly("SUCCESS Métiers de Absent :",
                "INFO Bûcheron : niveau " + levelOf(absent, InMemoryJobCatalog.LUMBERJACK) + " (10 XP)");
        assertThat(text(commands.known(admin, List.of("Personne")))).isEqualTo(NOBODY);
        assertThat(text(commands.known(admin, List.of("Absent", "trop")))).isEqualTo("ERROR Usage : JOBS [personnage]");
    }
}
