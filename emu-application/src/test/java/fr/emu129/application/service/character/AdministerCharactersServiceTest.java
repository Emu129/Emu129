package fr.emu129.application.service.character;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedBreeds;
import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryAccountRepository;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemorySpellbookRepository;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.character.AdministerCharactersUseCase.CharacterFile;
import fr.emu129.application.port.in.character.AdministerCharactersUseCase.Outcome;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.domain.account.Account;
import fr.emu129.domain.account.AccountDraft;
import fr.emu129.domain.account.PasswordHash;
import fr.emu129.domain.account.SecretChallenge;
import fr.emu129.domain.account.Username;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.alignment.HonourGrades;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPosition;

/** La fiche des personnages pour les maîtres du jeu : la liste, puis le niveau, le camp et le grade d'un personnage. */
class AdministerCharactersServiceTest {

    private static final int MAP = 7411;
    private static final CharacterId NOBODY = new CharacterId(9999);

    private final TestClock clock = new TestClock();
    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryAccountRepository accounts = new InMemoryAccountRepository();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final Inventories inventories = new Inventories(new InMemoryInventoryRepository(), characters, presence,
            new FixedExperience(), new Lives(characters, presence, clock));
    private final Progressions progressions = new Progressions(characters, presence, new FixedExperience(),
            new Spellbooks(new InMemorySpellbookRepository(), new FixedBreeds()), inventories);
    private final Allegiances allegiances = new Allegiances(characters, presence, progressions, clock);
    private final AdministerCharactersService service = new AdministerCharactersService(accounts, characters, presence,
            progressions, allegiances, id -> Optional.empty());
    private final PlayerCharacter online;
    private final PlayerCharacter offline;

    AdministerCharactersServiceTest() {
        maps.saveAll(List.of(new GameMap(MAP, "v", "", 15, 17, MapCoordinates.UNKNOWN, "HhGaeaaaaa".repeat(479))));
        offline = character("zoe", "Zelda");
        online = character("adam", "albert");
        new EnterGameService(maps, inventories, presence, new RecordingEventPublisher(), characters,
                new MapPosition(MAP, 311)).enterGame(online, new RecordingConnection());
    }

    private PlayerCharacter character(String username, String name) {
        Account account = accounts.add(new AccountDraft(new Username(username), new PasswordHash("x"), username,
                new SecretChallenge("q", "r"), 0));
        return characters.add(new CharacterDraft(account.id(), new CharacterName(name), Breed.IOP, Gender.MALE,
                new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO, new MapPosition(MAP, 100)));
    }

    private int levelOf(PlayerCharacter character) {
        return progressions.find(character.id()).orElseThrow().level().value();
    }

    @Test
    void theListIsSortedByNameAndSaysWhoIsInGame() {
        List<CharacterFile> files = service.list();

        assertThat(files).extracting(file -> file.character().name().value()).containsExactly("Albert", "Zelda");
        assertThat(files).extracting(CharacterFile::username).containsExactly("adam", "zoe");
        assertThat(files).extracting(CharacterFile::online).containsExactly(true, false);
        assertThat(files).allMatch(file -> file.guild().isEmpty());
    }

    @Test
    void theListShowsAnOnlineCharacterAsHeIsNow() {
        service.changeLevel(online.id(), 30);

        assertThat(service.list().getFirst().character().level().value()).isEqualTo(30);
    }

    @Test
    void theLevelChangesWithinBoundsInGameOrNot() {
        assertThat(service.changeLevel(online.id(), 50)).isEqualTo(Outcome.DONE);
        assertThat(service.changeLevel(offline.id(), Level.MAX)).isEqualTo(Outcome.DONE);
        assertThat(levelOf(online)).isEqualTo(50);
        assertThat(levelOf(offline)).isEqualTo(Level.MAX);
        assertThat(service.changeLevel(online.id(), Level.MIN)).isEqualTo(Outcome.DONE);
        assertThat(levelOf(online)).isEqualTo(Level.MIN);
        assertThat(service.changeLevel(online.id(), Level.MIN)).as("already there").isEqualTo(Outcome.DONE);

        assertThat(service.changeLevel(online.id(), Level.MIN - 1)).isEqualTo(Outcome.INVALID_LEVEL);
        assertThat(service.changeLevel(online.id(), Level.MAX + 1)).isEqualTo(Outcome.INVALID_LEVEL);
        assertThat(service.changeLevel(NOBODY, 10)).isEqualTo(Outcome.CHARACTER_NOT_FOUND);
        assertThat(levelOf(online)).isEqualTo(Level.MIN);
    }

    @Test
    void aFighterKeepsHisLevelUntilTheFightEnds() {
        presence.place(presence.find(online.id()).orElseThrow().inFight(true));

        assertThat(service.changeLevel(online.id(), 50)).isEqualTo(Outcome.FIGHTING);
        assertThat(levelOf(online)).isEqualTo(1);
    }

    @Test
    void theSideChangesForAKnownCharacter() {
        assertThat(service.changeAlignment(offline.id(), Alignment.BONTA)).isEqualTo(Outcome.DONE);
        assertThat(allegiances.of(offline.id()).alignment()).isEqualTo(Alignment.BONTA);
        assertThat(service.changeAlignment(NOBODY, Alignment.BONTA)).isEqualTo(Outcome.CHARACTER_NOT_FOUND);
    }

    @Test
    void theGradeNeedsASideAndStaysWithinBounds() {
        assertThat(service.changeGrade(online.id(), 5)).isEqualTo(Outcome.NEUTRAL);
        service.changeAlignment(online.id(), Alignment.BRAKMAR);

        assertThat(service.changeGrade(online.id(), 5)).isEqualTo(Outcome.DONE);
        assertThat(allegiances.of(online.id()).grade()).isEqualTo(5);
        assertThat(service.changeGrade(online.id(), 1)).isEqualTo(Outcome.DONE);
        assertThat(allegiances.of(online.id()).grade()).isEqualTo(1);
        assertThat(service.changeGrade(online.id(), HonourGrades.MAX_GRADE)).isEqualTo(Outcome.DONE);
        assertThat(allegiances.of(online.id()).grade()).isEqualTo(HonourGrades.MAX_GRADE);

        assertThat(service.changeGrade(online.id(), 0)).isEqualTo(Outcome.INVALID_GRADE);
        assertThat(service.changeGrade(online.id(), HonourGrades.MAX_GRADE + 1)).isEqualTo(Outcome.INVALID_GRADE);
        assertThat(service.changeGrade(NOBODY, 5)).isEqualTo(Outcome.CHARACTER_NOT_FOUND);
        assertThat(allegiances.of(online.id()).grade()).isEqualTo(HonourGrades.MAX_GRADE);
    }
}
