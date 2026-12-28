package fr.emu129.application.service.admin;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedBreeds;
import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryAchievementRepository;
import fr.emu129.application.fake.InMemoryCharacterJobRepository;
import fr.emu129.application.fake.InMemoryCharacterQuestRepository;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryItemTemplates;
import fr.emu129.application.fake.InMemoryJobCatalog;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemorySpellbookRepository;
import fr.emu129.application.fake.InMemoryTitleRepository;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.out.AchievementCatalog;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.achievement.Achievements;
import fr.emu129.application.service.character.Lives;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.character.Spellbooks;
import fr.emu129.application.service.character.Titles;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.job.Jobs;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.achievement.Achievement;
import fr.emu129.domain.achievement.Goal;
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

/** Les commandes de la console sur les succès : les consulter, les chercher, les donner, les retirer. */
class AchievementCommandsTest {

    private static final int MAP = 7411;
    /** Assez de succès pour dépasser ce qu'une réponse de la console affiche. */
    private static final int COUNT = 45;
    private static final int UNNAMED = COUNT;

    private final TestClock clock = new TestClock();
    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final Inventories inventories = new Inventories(new InMemoryInventoryRepository(), characters, presence,
            new FixedExperience(), new Lives(characters, presence, clock));
    private final Progressions progressions = new Progressions(characters, presence, new FixedExperience(),
            new Spellbooks(new InMemorySpellbookRepository(), new FixedBreeds()), inventories);
    private final List<Achievement> all = new ArrayList<>();
    private final Map<Integer, String> names = new HashMap<>();
    private final Achievements achievements = new Achievements(new AchievementCatalog() {
        @Override
        public List<Achievement> all() {
            return all;
        }

        @Override
        public Map<Integer, String> names() {
            return names;
        }
    }, new InMemoryAchievementRepository(), presence, progressions,
            new Titles(List::of, new InMemoryTitleRepository(), characters, presence),
            new Gifts(new InMemoryItemTemplates(), inventories, new SplittableRandom(1)),
            new Jobs(new InMemoryJobCatalog(), new InMemoryCharacterJobRepository(), presence, inventories, 1),
            new InMemoryCharacterQuestRepository(), maps, clock);
    private final AchievementCommands commands = new AchievementCommands(achievements, progressions);
    private final PlayerCharacter master = character("Gardien", 1);
    private final PlayerCharacter absent = character("Absent", 2);
    private final OnlinePlayer admin;

    AchievementCommandsTest() {
        maps.saveAll(List.of(new GameMap(MAP, "v", "", 15, 17, MapCoordinates.UNKNOWN, "HhGaeaaaaa".repeat(479))));
        for (int id = 1; id <= COUNT; id++) {
            all.add(new Achievement(id, 10, List.of(new Achievement.Objective(100 + id,
                    new Goal.DiscoverSubarea(500 + id))), 50, Map.of(), OptionalInt.empty()));
            if (id != UNNAMED) {
                names.put(id, id == 1 ? "Premiers pas" : "Explorateur " + id);
            }
        }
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

    private boolean has(PlayerCharacter character, int id) {
        return achievements.overview(character.id()).earned().stream()
                .anyMatch(earned -> earned.achievementId() == id);
    }

    @Test
    void anAchievementIsGivenOnceToTheAdminOrToANamedCharacter() {
        assertThat(text(commands.grant(admin, List.of("1"))))
                .isEqualTo("SUCCESS Gardien obtient le succès Premiers pas (1).");
        assertThat(has(master, 1)).isTrue();
        assertThat(text(commands.grant(admin, List.of("1"))))
                .isEqualTo("ERROR Gardien a déjà le succès Premiers pas (1).");
        assertThat(text(commands.grant(admin, List.of(String.valueOf(UNNAMED), "absent"))))
                .isEqualTo("SUCCESS Absent obtient le succès " + UNNAMED + ".");
        assertThat(has(absent, UNNAMED)).isTrue();
        assertThat(has(absent, 1)).isFalse();
    }

    @Test
    void givingNeedsAKnownAchievementAndAKnownCharacter() {
        String usage = "ERROR " + AchievementCommands.USAGE;

        assertThat(text(commands.grant(admin, List.of()))).isEqualTo(usage);
        assertThat(text(commands.grant(admin, List.of("1", "Absent", "trop")))).isEqualTo(usage);
        assertThat(text(commands.grant(admin, List.of("999")))).isEqualTo("ERROR Aucun succès numéro 999.");
        assertThat(text(commands.grant(admin, List.of("1", "Personne"))))
                .isEqualTo("ERROR Aucun personnage nommé Personne.");
    }

    @Test
    void wordsSearchAchievementsByName() {
        assertThat(lines(commands.grant(admin, List.of("premiers", "PAS")))).containsExactly("INFO 1 : Premiers pas");
        assertThat(text(commands.grant(admin, List.of("dragon"))))
                .isEqualTo("ERROR Aucun succès dont le nom contient « dragon ».");

        List<String> many = lines(commands.grant(admin, List.of("explorateur")));
        assertThat(many).hasSize(41).startsWith("INFO 2 : Explorateur 2")
                .endsWith("INFO … et 3 de plus : précise le nom.");
        assertThat(many.get(39)).isEqualTo("INFO 41 : Explorateur 41");
    }

    @Test
    void anAchievementIsTakenBack() {
        String usage = "ERROR " + AchievementCommands.REMOVE_USAGE;
        commands.grant(admin, List.of("1"));

        assertThat(text(commands.forget(admin, List.of("1")))).isEqualTo("SUCCESS Gardien n'a plus le succès Premiers "
                + "pas (1). Il revient tout seul s'il dépend de son niveau, de ses métiers ou de ses quêtes finies.");
        assertThat(has(master, 1)).isFalse();
        assertThat(text(commands.forget(admin, List.of("1"))))
                .isEqualTo("ERROR Gardien n'a pas le succès Premiers pas (1).");
        assertThat(text(commands.forget(admin, List.of("2", "Absent"))))
                .isEqualTo("ERROR Absent n'a pas le succès Explorateur 2 (2).");
        assertThat(text(commands.forget(admin, List.of()))).isEqualTo(usage);
        assertThat(text(commands.forget(admin, List.of("premiers")))).isEqualTo(usage);
        assertThat(text(commands.forget(admin, List.of("1", "Absent", "trop")))).isEqualTo(usage);
        assertThat(text(commands.forget(admin, List.of("999")))).isEqualTo("ERROR Aucun succès numéro 999.");
        assertThat(text(commands.forget(admin, List.of("1", "Personne"))))
                .isEqualTo("ERROR Aucun personnage nommé Personne.");
    }

    @Test
    void theSummaryCountsPointsAndListsWhatWaitsToBeClaimed() {
        assertThat(text(commands.known(admin, List.of()))).isEqualTo("SUCCESS Gardien : 0 succès, 0 points, 0 à réclamer.");
        commands.grant(admin, List.of("1", "Absent"));
        commands.grant(admin, List.of("2", "Absent"));

        assertThat(lines(commands.known(admin, List.of("Absent")))).containsExactly(
                "SUCCESS Absent : 2 succès, 20 points, 2 à réclamer.", "INFO   Premiers pas (1)",
                "INFO   Explorateur 2 (2)");
        assertThat(text(commands.known(admin, List.of("Personne")))).isEqualTo("ERROR Aucun personnage nommé Personne.");
        assertThat(text(commands.known(admin, List.of("Absent", "trop"))))
                .isEqualTo("ERROR Usage : ACHIEVEMENTS [personnage]");
    }

    @Test
    void aLongSummaryIsCutShort() {
        for (int id = 1; id <= COUNT; id++) {
            commands.grant(admin, List.of(String.valueOf(id)));
        }

        List<String> summary = lines(commands.known(admin, List.of()));
        assertThat(summary).hasSize(42).startsWith("SUCCESS Gardien : 45 succès, 450 points, 45 à réclamer.")
                .endsWith("INFO   … et 5 de plus.");
        assertThat(summary.get(40)).isEqualTo("INFO   Explorateur 40 (40)");

        for (int id = 41; id <= COUNT; id++) {
            commands.forget(admin, List.of(String.valueOf(id)));
        }
        assertThat(lines(commands.known(admin, List.of()))).hasSize(41).endsWith("INFO   Explorateur 40 (40)");
    }
}
