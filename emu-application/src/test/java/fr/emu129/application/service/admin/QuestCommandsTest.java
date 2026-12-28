package fr.emu129.application.service.admin;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedBreeds;
import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryCharacterQuestRepository;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryItemTemplates;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemoryQuestRepository;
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
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.quest.Quests;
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
import fr.emu129.domain.quest.Quest;
import fr.emu129.domain.quest.QuestObjective;
import fr.emu129.domain.quest.QuestReward;
import fr.emu129.domain.quest.QuestStep;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;

/** Les commandes de la console sur les quêtes : les voir, en commencer une, finir une étape, l'effacer. */
class QuestCommandsTest {

    private static final int MAP = 7411;
    private static final String NOBODY = "ERROR Aucun personnage nommé Personne.";

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final Inventories inventories = new Inventories(new InMemoryInventoryRepository(), characters, presence,
            new FixedExperience(), new Lives(characters, presence, new TestClock()));
    private final Spellbooks spellbooks = new Spellbooks(new InMemorySpellbookRepository(), new FixedBreeds());
    private final Progressions progressions = new Progressions(characters, presence, new FixedExperience(),
            spellbooks, inventories);
    private final InMemoryQuestRepository questData = new InMemoryQuestRepository();
    private final Quests quests = new Quests(questData, new InMemoryCharacterQuestRepository(), presence,
            progressions, new Gifts(new InMemoryItemTemplates(), inventories, new SplittableRandom(1)), inventories,
            spellbooks);
    private final QuestCommands commands = new QuestCommands(quests, progressions);
    private final PlayerCharacter master = character("Gardien", 1);
    private final PlayerCharacter absent = character("Absent", 2);
    private final OnlinePlayer admin;

    QuestCommandsTest() {
        maps.saveAll(List.of(new GameMap(MAP, "v", "", 15, 17, MapCoordinates.UNKNOWN, "HhGaeaaaaa".repeat(479))));
        new EnterGameService(maps, inventories, presence, new RecordingEventPublisher(), characters,
                new MapPosition(MAP, 311)).enterGame(master, new RecordingConnection());
        admin = presence.find(master.id()).orElseThrow();
        questData.save(new Quest(50, List.of(
                new QuestStep(1, List.of(QuestObjective.talkTo(11, 868), QuestObjective.talkTo(12, 869)),
                        QuestReward.NONE),
                new QuestStep(2, List.of(QuestObjective.talkTo(21, 870)), QuestReward.NONE))));
        questData.save(new Quest(60, List.of(new QuestStep(5, List.of(QuestObjective.talkTo(51, 868)),
                QuestReward.NONE))));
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

    private String start(String... arguments) {
        return text(commands.start(admin, List.of(arguments)));
    }

    private String next(String... arguments) {
        return text(commands.finishStep(admin, List.of(arguments)));
    }

    private String forget(String... arguments) {
        return text(commands.forget(admin, List.of(arguments)));
    }

    @Test
    void aQuestIsStartedOnceForOneselfOrForSomeoneElse() {
        assertThat(start("50")).isEqualTo("SUCCESS Gardien commence la quête 50.");
        assertThat(start("50")).isEqualTo("ERROR Gardien a déjà commencé la quête 50. Tape UNQUEST 50 pour l'effacer.");
        assertThat(start("50", "Absent")).isEqualTo("SUCCESS Absent commence la quête 50.");
        assertThat(quests.find(absent.id(), 50)).isPresent();

        assertThat(start("999")).isEqualTo("ERROR Aucune quête numéro 999.");
        assertThat(start("50", "Personne")).isEqualTo(NOBODY);
        assertThat(start()).isEqualTo("ERROR " + QuestCommands.QUEST_USAGE);
        assertThat(start("abc")).isEqualTo("ERROR " + QuestCommands.QUEST_USAGE);
        assertThat(start("50", "Absent", "trop")).isEqualTo("ERROR " + QuestCommands.QUEST_USAGE);
    }

    @Test
    void finishingAStepMovesToTheNextOneThenEndsTheQuest() {
        assertThat(next("50")).isEqualTo("ERROR Gardien n'a pas la quête 50 en cours.");
        start("50");

        assertThat(next("50")).isEqualTo("SUCCESS Gardien passe à l'étape 2 de la quête 50.");
        assertThat(next("50")).isEqualTo("SUCCESS Gardien a terminé la quête 50.");
        assertThat(next("50")).isEqualTo("ERROR Gardien n'a pas la quête 50 en cours.");

        start("60", "Absent");
        assertThat(next("60", "Absent")).isEqualTo("SUCCESS Absent a terminé la quête 60.");
        assertThat(next("60", "Personne")).isEqualTo(NOBODY);
        assertThat(next()).isEqualTo("ERROR " + QuestCommands.NEXT_USAGE);
        assertThat(next("abc")).isEqualTo("ERROR " + QuestCommands.NEXT_USAGE);
        assertThat(next("60", "Absent", "trop")).isEqualTo("ERROR " + QuestCommands.NEXT_USAGE);
    }

    @Test
    void anErasedQuestCanBeStartedAgain() {
        assertThat(forget("50")).isEqualTo("ERROR Gardien n'a pas la quête 50.");
        start("50");

        assertThat(forget("50")).isEqualTo("SUCCESS La quête 50 est effacée : Gardien peut la refaire.");
        assertThat(quests.find(master.id(), 50)).isEmpty();
        assertThat(start("50")).isEqualTo("SUCCESS Gardien commence la quête 50.");

        start("60", "Absent");
        assertThat(forget("60", "Absent")).isEqualTo("SUCCESS La quête 60 est effacée : Absent peut la refaire.");
        assertThat(forget("60", "Personne")).isEqualTo(NOBODY);
        assertThat(forget()).isEqualTo("ERROR " + QuestCommands.UNQUEST_USAGE);
        assertThat(forget("abc")).isEqualTo("ERROR " + QuestCommands.UNQUEST_USAGE);
        assertThat(forget("60", "Absent", "trop")).isEqualTo("ERROR " + QuestCommands.UNQUEST_USAGE);
    }

    @Test
    void theJournalShowsTheStepAndTheFulfilledObjectives() {
        assertThat(text(commands.known(admin, List.of()))).isEqualTo("INFO Gardien n'a aucune quête.");
        start("50");
        start("60");
        next("60");

        assertThat(lines(commands.known(admin, List.of()))).containsExactlyInAnyOrder("SUCCESS Quêtes de Gardien :",
                "INFO   quête 50 : étape 1, objectifs remplis aucun", "INFO   quête 60 : terminée")
                .startsWith("SUCCESS Quêtes de Gardien :");
        assertThat(text(commands.known(admin, List.of("Absent")))).isEqualTo("INFO Absent n'a aucune quête.");
        assertThat(text(commands.known(admin, List.of("Personne")))).isEqualTo(NOBODY);
        assertThat(text(commands.known(admin, List.of("Absent", "trop"))))
                .isEqualTo("ERROR Usage : QUESTS [personnage]");
    }
}
