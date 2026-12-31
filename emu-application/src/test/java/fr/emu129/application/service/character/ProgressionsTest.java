package fr.emu129.application.service.character;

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
import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.ItemNotification;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.BoostCosts;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.BreedProgression;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Characteristic;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.LevelGains;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.character.SpellSlot;
import fr.emu129.domain.character.SpellTemplate;
import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPosition;

/** L'expérience gagnée, son verrou, et les sorts qu'un personnage oublie ou remet à zéro. */
class ProgressionsTest {

    private static final int MAP = 7411;
    private static final CharacterId NOBODY = new CharacterId(9999);

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final Lives lives = new Lives(characters, presence, new TestClock());
    private final InMemoryInventoryRepository items = new InMemoryInventoryRepository();
    private final Inventories inventories = new Inventories(items, characters, presence,
            new FixedExperience(), lives);
    private final Spellbooks spellbooks = new Spellbooks(new InMemorySpellbookRepository(), new FixedBreeds());
    private final Progressions progressions = new Progressions(characters, presence, new FixedExperience(),
            spellbooks, inventories);
    private final RecordingConnection connection = new RecordingConnection();
    private final PlayerCharacter player;
    private final PlayerCharacter absent;

    ProgressionsTest() {
        maps.saveAll(List.of(new GameMap(MAP, "v", "", 15, 17, MapCoordinates.UNKNOWN, "HhGaeaaaaa".repeat(479))));
        player = character("Joueur", 1);
        absent = character("Absent", 2);
        new EnterGameService(maps, inventories, presence, new RecordingEventPublisher(), characters,
                new MapPosition(MAP, 311)).enterGame(player, connection);
        connection.received().clear();
    }

    private PlayerCharacter character(String name, long account) {
        return characters.add(new CharacterDraft(new AccountId(account), new CharacterName(name), Breed.IOP,
                Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(MAP, 100)));
    }

    private PlayerCharacter saved(PlayerCharacter character) {
        return characters.findById(character.id()).orElseThrow();
    }

    private <T extends GameNotification> List<T> received(Class<T> type) {
        return connection.received().stream().filter(type::isInstance).map(type::cast).toList();
    }

    @Test
    void experienceAddsUpAndShowsTheSheetWithoutChangingLevel() {
        PlayerCharacter richer = progressions.gainExperience(player.id(), 500).orElseThrow();

        assertThat(richer.progress().experience()).isEqualTo(500);
        assertThat(richer.level().value()).isEqualTo(1);
        assertThat(saved(player).progress().experience()).isEqualTo(500);
        assertThat(presence.find(player.id()).orElseThrow().character().progress().experience()).isEqualTo(500);
        assertThat(received(ItemNotification.PodsChanged.class)).hasSize(1);
        assertThat(received(CharacterNotification.LevelChanged.class)).isEmpty();
    }

    @Test
    void enoughExperienceRaisesTheLevel() {
        PlayerCharacter raised = progressions.gainExperience(player.id(), FixedExperience.floorOf(3) + 100)
                .orElseThrow();

        assertThat(raised.level().value()).isEqualTo(3);
        assertThat(received(CharacterNotification.LevelChanged.class))
                .containsExactly(new CharacterNotification.LevelChanged(3));
        assertThat(saved(player).level().value()).isEqualTo(3);
    }

    @Test
    void aGainedLevelGivesAllTheLifeBack() {
        lives.setLifeLost(player.id(), 30);
        lives.setLifeLost(absent.id(), 30);

        progressions.gainExperience(player.id(), FixedExperience.floorOf(2) - 1);
        assertThat(saved(player).lifeLost()).as("no level gained yet").isEqualTo(30);

        progressions.gainExperience(player.id(), 1);
        progressions.gainExperience(absent.id(), FixedExperience.floorOf(2));

        assertThat(saved(player).lifeLost()).isZero();
        assertThat(saved(absent).lifeLost()).as("even out of the game").isZero();
        assertThat(received(CharacterNotification.CharacteristicsChanged.class).getLast().sheet().character()
                .lifeLost()).as("the sheet shows it").isZero();
    }

    @Test
    void stayingAtTheSameLevelGivesNoLifeBack() {
        progressions.changeLevel(player.id(), new Level(10));
        lives.setLifeLost(player.id(), 30);

        progressions.changeLevel(player.id(), new Level(10));

        assertThat(saved(player).lifeLost()).isEqualTo(30);
    }

    @Test
    void theExactFloorOfALevelIsEnoughToReachIt() {
        assertThat(progressions.gainExperience(absent.id(), FixedExperience.floorOf(2)).orElseThrow().level().value())
                .isEqualTo(2);
        assertThat(progressions.gainExperience(player.id(), FixedExperience.floorOf(2) - 1).orElseThrow().level()
                .value()).isEqualTo(1);
    }

    @Test
    void nothingIsGainedWithoutExperienceOrWithTheLockOn() {
        assertThat(progressions.gainExperience(player.id(), 0).orElseThrow().progress().experience()).isZero();
        assertThat(progressions.gainExperience(player.id(), -5).orElseThrow().progress().experience()).isZero();
        assertThat(progressions.gainExperience(NOBODY, 500)).isEmpty();
        assertThat(connection.received()).isEmpty();

        progressions.lockExperience(player.id(), true);
        assertThat(progressions.isExperienceLocked(player.id())).isTrue();
        assertThat(progressions.gainExperience(player.id(), 500).orElseThrow().progress().experience()).isZero();
        assertThat(connection.received()).isEmpty();

        progressions.lockExperience(player.id(), false);
        assertThat(progressions.gainExperience(player.id(), 1).orElseThrow().progress().experience()).isEqualTo(1);
    }

    @Test
    void aForgottenSpellGoesBackToLevelOneAndRefundsItsPoints() {
        spellbooks.save(player.id(), spellbooks.load(player.id()).teach(FixedBreeds.PRESSION, 4));

        assertThat(progressions.forgetSpell(player.id(), FixedBreeds.PRESSION)).isTrue();

        assertThat(spellbooks.load(player.id()).find(FixedBreeds.PRESSION).orElseThrow().level()).isEqualTo(1);
        assertThat(saved(player).progress().spellPoints()).as("1 + 2 + 3 points").isEqualTo(6);
        assertThat(received(CharacterNotification.SpellLevelForgotten.class))
                .containsExactly(new CharacterNotification.SpellLevelForgotten(4, 6));
        assertThat(received(CharacterNotification.SpellsChanged.class))
                .containsExactly(new CharacterNotification.SpellsChanged(spellbooks.load(player.id())));
        assertThat(received(ItemNotification.PodsChanged.class)).as("the sheet follows").hasSize(1);
    }

    @Test
    void aSpellUnknownOrAlreadyAtLevelOneIsNotForgotten() {
        spellbooks.save(player.id(), spellbooks.load(player.id()).teach(FixedBreeds.PRESSION, 1));

        assertThat(progressions.forgetSpell(player.id(), FixedBreeds.PRESSION)).isFalse();
        assertThat(progressions.forgetSpell(player.id(), FixedBreeds.EPEE_DIVINE)).isFalse();
        assertThat(progressions.forgetSpell(NOBODY, FixedBreeds.PRESSION)).isFalse();
        assertThat(saved(player).progress().spellPoints()).isZero();
        assertThat(connection.received()).isEmpty();
    }

    @Test
    void resettingSpellsTellsThePlayerHisNewSpellbookAndSheet() {
        progressions.changeLevel(player.id(), new Level(10));
        spellbooks.save(player.id(), spellbooks.load(player.id()).teach(FixedBreeds.PRESSION, 3));
        connection.received().clear();

        PlayerCharacter reset = progressions.resetSpells(player.id()).orElseThrow();

        assertThat(reset.progress().spellPoints()).isEqualTo(9);
        assertThat(spellbooks.load(player.id()).find(FixedBreeds.PRESSION).orElseThrow().level()).isEqualTo(1);
        assertThat(received(CharacterNotification.SpellsChanged.class))
                .containsExactly(new CharacterNotification.SpellsChanged(spellbooks.load(player.id())));
        assertThat(received(ItemNotification.PodsChanged.class)).hasSize(1);
        assertThat(progressions.resetSpells(NOBODY)).isEmpty();
    }

    /** Des sorts qui montent seuls : rien à oublier, et remettre les sorts à zéro ne leur fait pas perdre leur rang. */
    @Test
    void automaticRanksComeFromTheLevelAlone() {
        BreedProgression season = new BreedProgression(List.of(new SpellTemplate(201, "Tir", List.of(1, 50, 100))),
                BoostCosts.DEFAULT, true);
        Spellbooks automatic = new Spellbooks(new InMemorySpellbookRepository(), breed -> season);
        Progressions ranked = new Progressions(characters, presence, new FixedExperience(), automatic, inventories);

        ranked.changeLevel(player.id(), new Level(60));
        assertThat(automatic.load(player.id()).slots()).containsExactly(new SpellSlot(201, 2, 1));

        assertThat(ranked.forgetSpell(player.id(), 201)).isFalse();
        ranked.resetSpells(player.id());
        assertThat(automatic.load(player.id()).slots()).containsExactly(new SpellSlot(201, 2, 1));
    }

    @Test
    void resettingCharacteristicsShowsTheSheet() {
        assertThat(progressions.resetCharacteristics(player.id())).isPresent();
        assertThat(received(ItemNotification.PodsChanged.class)).hasSize(1);
        assertThat(progressions.resetCharacteristics(NOBODY)).isEmpty();
    }

    /** Hors du jeu, avec une coiffe équipée, un point investi, un point de parchemin et le sort du temple Iop. */
    @Test
    void anotherClassKeepsWhatTheCharacterEarned() {
        progressions.changeLevel(absent.id(), new Level(10));
        progressions.save(saved(absent).boost(Characteristic.STRENGTH, new FixedBreeds().progressionOf(Breed.IOP).costs())
                .orElseThrow().gainingCharacteristic(Characteristic.STRENGTH, 1));
        spellbooks.save(absent.id(), new Spellbook(List.of(new SpellSlot(FixedBreeds.PRESSION, 4, 1),
                new SpellSlot(Breed.IOP.doppleSpellId(), 1, 2))));
        inventories.give(absent.id(), new ItemTemplate(2411, "Coiffe", 16, ItemSuperType.HAT, 1, 10, 100, List.of()), 1,
                List.of());
        items.move(inventories.of(absent.id()).items().getFirst().id(), Optional.of(EquipmentSlot.HAT));

        progressions.changeBreed(absent.id(), Breed.CRA);

        PlayerCharacter cra = saved(absent);
        assertThat(cra.breed()).isEqualTo(Breed.CRA);
        assertThat(cra.level()).isEqualTo(new Level(10));
        assertThat(cra.progress().characteristicPoints()).isEqualTo(45);
        assertThat(cra.progress().spellPoints()).isEqualTo(9);
        assertThat(cra.baseCharacteristics().get(Characteristic.STRENGTH)).isEqualTo(1);
        assertThat(spellbooks.load(absent.id()).find(Breed.CRA.doppleSpellId())).isPresent();
        assertThat(spellbooks.load(absent.id()).find(Breed.IOP.doppleSpellId())).isEmpty();
        assertThat(spellbooks.load(absent.id()).find(FixedBreeds.PRESSION).orElseThrow().level()).isEqualTo(1);
        assertThat(inventories.of(absent.id()).items()).hasSize(1).noneMatch(Item::isEquipped);
    }

    @Test
    void aLevelChangeKnowsWhetherItWentDown() {
        Progressions.LevelChange up = progressions.changeLevel(player.id(), new Level(10)).orElseThrow();
        Progressions.LevelChange same = progressions.changeLevel(player.id(), new Level(10)).orElseThrow();
        Progressions.LevelChange down = progressions.changeLevel(player.id(), new Level(9)).orElseThrow();

        assertThat(up.lowered()).isFalse();
        assertThat(same.lowered()).isFalse();
        assertThat(down.lowered()).isTrue();
        assertThat(up.learned()).extracting(spell -> spell.id())
                .contains(FixedBreeds.CONCENTRATION, FixedBreeds.EPEE_DIVINE);
        assertThat(progressions.changeLevel(NOBODY, new Level(2))).isEmpty();
    }

    @Test
    void aServerWithoutSpellPointsGivesNoneWhateverTheWayUp() {
        Progressions season = new Progressions(characters, presence, new FixedExperience(), spellbooks, inventories,
                new LevelGains(5, 0));
        season.gainExperience(player.id(), FixedExperience.floorOf(3));
        season.changeLevel(player.id(), new Level(10));
        assertThat(saved(player).progress().spellPoints()).isZero();
        assertThat(saved(player).progress().characteristicPoints()).isEqualTo(45);

        assertThat(season.resetSpells(player.id()).orElseThrow().progress().spellPoints()).isZero();
        season.changeLevel(player.id(), new Level(5));
        assertThat(saved(player).progress().spellPoints()).isZero();
        assertThat(season.resetCharacteristics(player.id()).orElseThrow().progress().characteristicPoints())
                .isEqualTo(20);
    }
}
