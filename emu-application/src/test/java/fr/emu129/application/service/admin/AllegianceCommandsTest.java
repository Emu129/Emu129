package fr.emu129.application.service.admin;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedBreeds;
import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemorySpellbookRepository;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.character.Allegiances;
import fr.emu129.application.service.character.Lives;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.character.Spellbooks;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.alignment.Allegiance;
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
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;

/** Les commandes de la console sur le camp, le grade, l'honneur et la spécialisation d'un personnage. */
class AllegianceCommandsTest {

    private static final int MAP = 7411;

    private final TestClock clock = new TestClock();
    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final Inventories inventories = new Inventories(new InMemoryInventoryRepository(), characters, presence,
            new FixedExperience(), new Lives(characters, presence, clock));
    private final Progressions progressions = new Progressions(characters, presence, new FixedExperience(),
            new Spellbooks(new InMemorySpellbookRepository(), new FixedBreeds()), inventories);
    private final Allegiances allegiances = new Allegiances(characters, presence, progressions, clock);
    private final AllegianceCommands commands = new AllegianceCommands(allegiances, progressions);
    private final PlayerCharacter master = character("Gardien", 1);
    private final PlayerCharacter absent = character("Absent", 2);
    private final OnlinePlayer admin;

    AllegianceCommandsTest() {
        maps.saveAll(List.of(new GameMap(MAP, "v", "", 15, 17, MapCoordinates.UNKNOWN, "HhGaeaaaaa".repeat(479))));
        new EnterGameService(maps, inventories, presence, new RecordingEventPublisher(), characters,
                new MapPosition(MAP, 311), id -> Optional.empty(), id -> Optional.empty())
                .enterGame(master, new RecordingConnection());
        admin = presence.find(master.id()).orElseThrow();
    }

    private PlayerCharacter character(String name, long account) {
        return characters.add(new CharacterDraft(new AccountId(account), new CharacterName(name), Breed.IOP,
                Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(MAP, 100)));
    }

    private static String text(ConsoleReply reply) {
        assertThat(reply.lines()).hasSize(1);
        return reply.lines().getFirst().level() + " " + reply.lines().getFirst().text();
    }

    private Allegiance of(PlayerCharacter character) {
        return allegiances.of(character.id());
    }

    @Test
    void alignInfoDescribesTheSideOfTheAdminOrOfANamedCharacter() {
        assertThat(text(commands.align(admin, List.of("INFO")))).isEqualTo("SUCCESS Gardien est neutre.");
        assertThat(text(commands.align(admin, List.of("info", "absent")))).isEqualTo("SUCCESS Absent est neutre.");
        assertThat(text(commands.align(admin, List.of("INFO", "Personne"))))
                .isEqualTo("ERROR Aucun personnage nommé Personne.");
    }

    @Test
    void alignMakesTheCharacterJoinASideAsARecruit() {
        assertThat(text(commands.align(admin, List.of("1")))).isEqualTo("SUCCESS Gardien est Bontarien : grade 1, "
                + "0 honneur, 0 déshonneur, niveau d'alignement 1, spécialisation 1 (recrue).");
        assertThat(text(commands.align(admin, List.of("2", "absent")))).startsWith("SUCCESS Absent est Brâkmarien :");
        assertThat(of(master).alignment()).isEqualTo(Alignment.BONTA);
        assertThat(of(absent).alignment()).isEqualTo(Alignment.BRAKMAR);
        assertThat(text(commands.align(admin, List.of("3", "Absent")))).startsWith("SUCCESS Absent est mercenaire :");
        assertThat(text(commands.align(admin, List.of("0", "Absent")))).isEqualTo("SUCCESS Absent est neutre.");
    }

    @Test
    void alignRefusesASideAlreadyJoinedAnUnknownSideOrAnUnknownCharacter() {
        commands.align(admin, List.of("1"));

        assertThat(text(commands.align(admin, List.of("1")))).isEqualTo("ERROR Gardien est déjà de ce camp.");
        assertThat(text(commands.align(admin, List.of("1", "Personne"))))
                .isEqualTo("ERROR Aucun personnage nommé Personne.");
        for (List<String> wrong : List.of(List.<String>of(), List.of("4"), List.of("-1"), List.of("Bonta"),
                List.of("1", "Absent", "trop"), List.of("INFO", "Absent", "trop"))) {
            assertThat(text(commands.align(admin, wrong))).isEqualTo("ERROR " + AllegianceCommands.ALIGN_USAGE);
        }
    }

    @Test
    void gradeGivesTheHonourAtWhichTheGradeStarts() {
        commands.align(admin, List.of("1"));

        assertThat(text(commands.grade(admin, List.of("3")))).contains("grade 3, 1500 honneur");
        assertThat(text(commands.grade(admin, List.of("up")))).contains("grade 4, 3000 honneur");
        assertThat(text(commands.grade(admin, List.of("DOWN")))).contains("grade 3, 1500 honneur");
        assertThat(text(commands.grade(admin, List.of("10")))).contains("grade 10, 17500 honneur");
        assertThat(text(commands.grade(admin, List.of("1")))).contains("grade 1, 0 honneur");
        assertThat(of(master).grade()).isEqualTo(1);
    }

    @Test
    void gradeStopsAtTheFirstAndAtTheLastGrade() {
        commands.align(admin, List.of("1"));

        assertThat(text(commands.grade(admin, List.of("DOWN")))).isEqualTo("ERROR Gardien est déjà au grade 1.");
        commands.grade(admin, List.of("10"));
        assertThat(text(commands.grade(admin, List.of("UP")))).isEqualTo("ERROR Gardien est déjà au grade 10.");
        assertThat(text(commands.grade(admin, List.of("10")))).isEqualTo("ERROR Gardien est déjà au grade 10.");
    }

    @Test
    void gradeRefusesANeutralCharacterAWrongGradeOrAnUnknownCharacter() {
        assertThat(text(commands.grade(admin, List.of("3"))))
                .isEqualTo("ERROR Gardien est neutre : donne-lui d'abord un camp avec ALIGN.");
        commands.align(admin, List.of("1"));
        for (List<String> wrong : List.of(List.<String>of(), List.of("0"), List.of("11"), List.of("haut"),
                List.of("3", "Absent", "trop"))) {
            assertThat(text(commands.grade(admin, wrong))).isEqualTo("ERROR " + AllegianceCommands.GRADE_USAGE);
        }
        assertThat(text(commands.grade(admin, List.of("3", "Personne"))))
                .isEqualTo("ERROR Aucun personnage nommé Personne.");
        assertThat(of(master).grade()).isEqualTo(1);
    }

    @Test
    void honourDisgraceLevelAndSpecializationAreSetToTheValueAsked() {
        commands.align(admin, List.of("1"));

        assertThat(text(commands.honour(admin, List.of("600")))).contains("grade 2, 600 honneur, 0 déshonneur");
        assertThat(text(commands.honour(admin, List.of("100")))).contains("grade 1, 100 honneur, 0 déshonneur");
        assertThat(text(commands.disgrace(admin, List.of("5")))).contains("100 honneur, 5 déshonneur");
        assertThat(text(commands.disgrace(admin, List.of("2")))).contains("100 honneur, 2 déshonneur");
        assertThat(text(commands.level(admin, List.of("40")))).contains("niveau d'alignement 40, spécialisation 1 ");
        assertThat(text(commands.specialization(admin, List.of("12"))))
                .contains("niveau d'alignement 40, spécialisation 12");
        assertThat(of(master)).isEqualTo(new Allegiance(Alignment.BONTA, 40, 100, 2, of(master).wingsShown(), 12));
    }

    @Test
    void theValuesAskedStayWithinTheirLimits() {
        commands.align(admin, List.of("1"));

        assertThat(text(commands.honour(admin, List.of("18000")))).contains("18000 honneur");
        assertThat(text(commands.honour(admin, List.of("18001"))))
                .isEqualTo("ERROR Usage : HONOUR <0 à 18000> [personnage]");
        assertThat(text(commands.honour(admin, List.of("-1")))).startsWith("ERROR Usage : HONOUR");
        assertThat(text(commands.disgrace(admin, List.of("500")))).contains("500 déshonneur");
        assertThat(text(commands.disgrace(admin, List.of("501"))))
                .isEqualTo("ERROR Usage : DISGRACE <0 à 500> [personnage]");
        assertThat(text(commands.level(admin, List.of("100")))).contains("niveau d'alignement 100");
        assertThat(text(commands.level(admin, List.of("101"))))
                .isEqualTo("ERROR Usage : ALIGNLEVEL <0 à 100> [personnage]");
        assertThat(text(commands.specialization(admin, List.of("40")))).contains("spécialisation 40");
        assertThat(text(commands.specialization(admin, List.of("41"))))
                .isEqualTo("ERROR Usage : SPECIALIZATION <0 à 40> [personnage]");
        assertThat(text(commands.specialization(admin, List.of()))).startsWith("ERROR Usage : SPECIALIZATION");
        assertThat(text(commands.honour(admin, List.of("1", "Absent", "trop")))).startsWith("ERROR Usage : HONOUR");
    }

    @Test
    void aValueIsSetOnANamedCharacterWhoHasASide() {
        assertThat(text(commands.honour(admin, List.of("600", "Absent"))))
                .isEqualTo("ERROR Absent est neutre : donne-lui d'abord un camp avec ALIGN.");
        assertThat(text(commands.honour(admin, List.of("600", "Personne"))))
                .isEqualTo("ERROR Aucun personnage nommé Personne.");
        commands.align(admin, List.of("2", "Absent"));

        assertThat(text(commands.honour(admin, List.of("600", "absent")))).startsWith("SUCCESS Absent est Brâkmarien")
                .contains("grade 2, 600 honneur");
        assertThat(of(absent).honour()).isEqualTo(600);
        assertThat(of(master)).isEqualTo(Allegiance.NEUTRAL);
    }
}
