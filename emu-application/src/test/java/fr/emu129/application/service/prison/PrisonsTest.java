package fr.emu129.application.service.prison;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedBreeds;
import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryCombatData;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryItemTemplates;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryMonsterRepository;
import fr.emu129.application.fake.InMemoryNpcRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemoryPrismRepository;
import fr.emu129.application.fake.InMemoryPrisonerRepository;
import fr.emu129.application.fake.InMemorySpellbookRepository;
import fr.emu129.application.fake.InMemoryTeleporters;
import fr.emu129.application.fake.InMemoryVillageOwnerRepository;
import fr.emu129.application.fake.ManualFightScheduler;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.service.character.Allegiances;
import fr.emu129.application.service.character.Defeats;
import fr.emu129.application.service.character.Energies;
import fr.emu129.application.service.character.Lives;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.character.SavePoints;
import fr.emu129.application.service.character.Spellbooks;
import fr.emu129.application.service.conquest.Dominion;
import fr.emu129.application.service.fight.FightService;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.alignment.Allegiance;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.conquest.Territories;
import fr.emu129.domain.conquest.Village;
import fr.emu129.domain.conquest.VillageHeart;
import fr.emu129.domain.fight.FightPlaces;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.prison.PenalCode;
import fr.emu129.domain.prison.Prison;
import fr.emu129.domain.prison.Prisoner;
import fr.emu129.domain.prison.Sentence;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPopulator;

/** La prison des cités : qui y va, et comment on en sort. */
class PrisonsTest {

    private static final int BONTA_STREET = 7410;
    private static final int FIELD = 7411;
    private static final int VILLAGE_SQUARE = 7412;
    private static final int SAVE_POINT = 7400;
    private static final int JAIL = 7413;
    private static final int JAIL_DOOR = 7414;
    private static final int BONTA_CITY = 1;
    private static final int COUNTRYSIDE = 2;
    private static final int VILLAGE = 3;
    private static final int GUARD = 330;
    private static final int HOPELESS = 1288;
    private static final int FIRST_GRADE = 2859;
    private static final MapPosition CELL = new MapPosition(JAIL, 236);
    private static final MapPosition EXIT = new MapPosition(JAIL, 66);
    private static final MapPosition OUTSIDE = new MapPosition(JAIL_DOOR, 178);

    private static final int GUARDIAN = 0;
    private static final int INTRUDER = 1;
    private static final int COMRADE = 2;
    private static final int PEASANT = 3;

    private final TestClock clock = new TestClock();
    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final Lives lives = new Lives(characters, presence, clock);
    private final InMemoryMonsterRepository monsters = new InMemoryMonsterRepository();
    private final Inventories inventories = new Inventories(new InMemoryInventoryRepository(), characters, presence,
            new FixedExperience(), lives);
    private final EnterGameService enterGame = new EnterGameService(maps, inventories, presence,
            new RecordingEventPublisher(), characters, new MapPosition(SAVE_POINT, 311), id -> Optional.empty(),
            id -> Optional.empty());
    private final InMemorySpellbookRepository spellbooks = new InMemorySpellbookRepository();
    private final Progressions progressions = new Progressions(characters, presence, new FixedExperience(),
            new Spellbooks(spellbooks, new FixedBreeds()), inventories);
    private final Allegiances allegiances = new Allegiances(characters, presence, progressions, clock);
    private final InMemoryItemTemplates templates = new InMemoryItemTemplates().save(
            new ItemTemplate(Prisons.DETENTION_PAPER, "Papier de détention", 87, ItemSuperType.CONSUMABLE, 1, 1, 0,
                    List.of()));
    private final Gifts gifts = new Gifts(templates, inventories, new SplittableRandom(3));
    private final Energies energies = new Energies(characters, presence);
    private final SavePoints savePoints = new SavePoints(characters, new MapPosition(SAVE_POINT, 311));
    private final FightService fights = new FightService(presence, maps, new MapPopulations(
            new InMemoryNpcRepository(), monsters, new InMemoryTeleporters(), new MapPopulator(new SplittableRandom(1)),
            clock), new InMemoryCombatData(), monsters, inventories, spellbooks, lives, progressions, gifts,
            new Defeats(energies, savePoints, characters, presence, Optional.empty()),
            allegiances, new ManualFightScheduler(), Optional.empty(), clock, new SplittableRandom(2));
    private final Village village = new Village(VILLAGE,
            new VillageHeart(new MapPosition(VILLAGE_SQUARE, 300), 283, 284), VILLAGE_SQUARE, Set.of(),
            new MapPosition(VILLAGE_SQUARE, 310), Alignment.BRAKMAR);
    private final Territories territories = new Territories(Map.of(BONTA_CITY, 7, COUNTRYSIDE, 0, VILLAGE, 20),
            Map.of(COUNTRYSIDE, Set.of(VILLAGE), VILLAGE, Set.of(COUNTRYSIDE)), List.of(village), Map.of());
    private final InMemoryPrismRepository prisms = new InMemoryPrismRepository();
    private final InMemoryVillageOwnerRepository villageOwners = new InMemoryVillageOwnerRepository();
    private final Dominion dominion = new Dominion(prisms, villageOwners, () -> territories, clock);
    private final InMemoryPrisonerRepository prisoners = new InMemoryPrisonerRepository();
    private final PenalCode code = new PenalCode(List.of(new Prison(Alignment.BONTA, CELL, GUARD, HOPELESS)),
            Map.of(1, new Sentence(Duration.ofMinutes(2), FIRST_GRADE)));
    private final Prisons prisons = new Prisons(() -> code, prisoners, presence, characters, maps, allegiances, dominion,
            energies, savePoints, gifts, clock);
    private final List<PlayerCharacter> players = new ArrayList<>();
    private final List<RecordingConnection> connections = new ArrayList<>();

    PrisonsTest() {
        maps.saveAll(List.of(map(SAVE_POINT, COUNTRYSIDE), map(BONTA_STREET, BONTA_CITY), map(FIELD, COUNTRYSIDE),
                map(VILLAGE_SQUARE, VILLAGE), map(JAIL, BONTA_CITY), map(JAIL_DOOR, BONTA_CITY)));
        for (int map : List.of(BONTA_STREET, FIELD, VILLAGE_SQUARE)) {
            maps.placeFights(map, new FightPlaces(List.of(200, 201, 202), List.of(250, 251, 252)));
        }
        fights.holdLosersWith(prisons);
    }

    private static GameMap map(int id, int subArea) {
        return new GameMap(id, "v", "", 15, 17, new MapCoordinates(id - FIELD, 4, subArea),
                "HhGaeaaaaa".repeat(479));
    }

    private void gather(int mapId) {
        for (String name : List.of("Gardien", "Intrus", "Camarade", "Paysan")) {
            PlayerCharacter player = characters.add(new CharacterDraft(new AccountId(players.size() + 1),
                    new CharacterName(name), Breed.IOP, Gender.MALE, new Level(100),
                    new Progress(FixedExperience.floorOf(100), 0, 0), Colors.DEFAULT, new Kamas(0),
                    new MapPosition(mapId, 100 + players.size())));
            players.add(player);
            connections.add(new RecordingConnection());
            enterGame.enterGame(player, connections.getLast());
        }
        enlist(GUARDIAN, Alignment.BONTA);
        enlist(INTRUDER, Alignment.BRAKMAR);
        enlist(COMRADE, Alignment.BRAKMAR);
    }

    private void enlist(int index, Alignment side) {
        allegiances.join(id(index), side);
        allegiances.change(id(index), Allegiance::showingWings);
    }

    private CharacterId id(int index) {
        return players.get(index).id();
    }

    private void loseAgainst(int winner, int loser) {
        assertThat(fights.aggress(id(winner), id(loser))).isTrue();
        assertThat(fights.winFight(id(winner))).isTrue();
    }

    private MapPosition positionOf(int index) {
        return presence.find(id(index)).orElseThrow().character().position();
    }

    private boolean told(int index, String text) {
        return connections.get(index).received().stream().filter(ChatNotification.Information.class::isInstance)
                .map(ChatNotification.Information.class::cast).anyMatch(message -> message.text().contains(text));
    }

    private void capture() {
        gather(BONTA_STREET);
        loseAgainst(GUARDIAN, INTRUDER);
        assertThat(positionOf(INTRUDER)).isEqualTo(CELL);
    }

    // ------------------------------------------------------------------ l'arrestation

    @Test
    void whoLosesInTheEnemyCityIsLockedUpWithHisPaper() {
        capture();

        assertThat(prisoners.find(id(INTRUDER))).contains(
                new Prisoner(id(INTRUDER), Alignment.BONTA, 1, clock.instant()));
        assertThat(inventories.of(id(INTRUDER)).items()).extracting(item -> item.template().id())
                .containsExactly(Prisons.DETENTION_PAPER);
        assertThat(told(INTRUDER, "prisonnier")).isTrue();
        assertThat(characters.findById(id(INTRUDER)).orElseThrow().position()).as("kept by the save").isEqualTo(CELL);
    }

    @Test
    void whoFleesInTheEnemyCityIsLockedUpToo() {
        gather(BONTA_STREET);
        assertThat(fights.aggress(id(GUARDIAN), id(INTRUDER))).isTrue();
        fights.flee(id(INTRUDER));

        assertThat(positionOf(INTRUDER)).isEqualTo(CELL);
    }

    @Test
    void citizensAndNeutralsAreNotTakenInBonta() {
        gather(BONTA_STREET);
        loseAgainst(INTRUDER, GUARDIAN);
        assertThat(positionOf(GUARDIAN).mapId()).as("at home").isEqualTo(SAVE_POINT);
        loseAgainst(COMRADE, PEASANT);
        assertThat(positionOf(PEASANT).mapId()).as("neutral").isEqualTo(SAVE_POINT);
        assertThat(prisoners.findHeldBy(Alignment.BONTA)).isEmpty();
    }

    @Test
    void nobodyIsTakenInTheCountryside() {
        gather(FIELD);
        loseAgainst(GUARDIAN, INTRUDER);

        assertThat(positionOf(INTRUDER).mapId()).isEqualTo(SAVE_POINT);
        assertThat(told(INTRUDER, "prisonnier")).isFalse();
    }

    @Test
    void aVillageOfHisSideIsNoDanger() {
        gather(VILLAGE_SQUARE);
        loseAgainst(GUARDIAN, INTRUDER);
        assertThat(positionOf(INTRUDER).mapId()).as("village of his side").isEqualTo(SAVE_POINT);
    }

    @Test
    void aVillageOfTheEnemyLeadsToHisPrison() {
        villageOwners.save(VILLAGE, Alignment.BONTA);
        gather(VILLAGE_SQUARE);
        loseAgainst(GUARDIAN, INTRUDER);
        assertThat(positionOf(INTRUDER)).isEqualTo(CELL);
    }

    // ------------------------------------------------------------------ la détention

    @Test
    void thePrisonerWaitsForTheEndOfHisSentence() {
        capture();
        assertThat(prisons.greetingFor(presence.find(id(INTRUDER)).orElseThrow(), GUARD)).hasValue(FIRST_GRADE);
        assertThat(prisons.greetingFor(presence.find(id(INTRUDER)).orElseThrow(), GUARD + 1)).isEmpty();

        clock.advance(Duration.ofSeconds(30));
        assertThat(prisons.tryRelease(id(INTRUDER), false)).isFalse();
        assertThat(told(INTRUDER, "dans 2 min")).isTrue();
        assertThat(prisons.mayPass(id(INTRUDER), EXIT, OUTSIDE)).as("the door stays shut").isFalse();

        clock.advance(Duration.ofSeconds(90));
        assertThat(prisons.mayPass(id(INTRUDER), EXIT, OUTSIDE)).isTrue();
        assertThat(prisoners.find(id(INTRUDER))).isEmpty();
        assertThat(prisons.greetingFor(presence.find(id(INTRUDER)).orElseThrow(), GUARD)).as("free").isEmpty();
    }

    @Test
    void bailFreesAtOnce() {
        capture();
        assertThat(prisons.canPayBail(id(INTRUDER))).isTrue();

        assertThat(prisons.tryRelease(id(INTRUDER), true)).isTrue();
        assertThat(prisons.canPayBail(id(INTRUDER))).as("already free").isFalse();
        assertThat(prisons.releasePositionOf(id(INTRUDER))).isEqualTo(new MapPosition(SAVE_POINT, 311));
    }

    @Test
    void onlyAComradeFreesAHighGrade() {
        gather(BONTA_STREET);
        allegiances.reachGrade(id(INTRUDER), 9);
        loseAgainst(GUARDIAN, INTRUDER);
        assertThat(prisoners.find(id(INTRUDER)).orElseThrow().grade()).isGreaterThan(1);
        assertThat(prisons.greetingFor(presence.find(id(INTRUDER)).orElseThrow(), GUARD)).hasValue(HOPELESS);
        clock.advance(Duration.ofDays(2));
        assertThat(prisons.canPayBail(id(INTRUDER))).isFalse();
        assertThat(prisons.tryRelease(id(INTRUDER), true)).isFalse();
        assertThat(told(INTRUDER, "Seul un compatriote")).isTrue();

        assertThat(prisons.mayPass(id(GUARDIAN), OUTSIDE, EXIT)).isTrue();
        assertThat(prisons.mayPass(id(PEASANT), OUTSIDE, EXIT)).isTrue();
        assertThat(prisoners.find(id(INTRUDER))).as("neither an enemy nor a neutral frees him").isPresent();

        assertThat(prisons.mayPass(id(COMRADE), OUTSIDE, EXIT)).isTrue();
        assertThat(prisoners.find(id(INTRUDER))).isEmpty();
        assertThat(told(INTRUDER, "Camarade est venu")).isTrue();
        assertThat(told(COMRADE, "Vous avez délivré")).isTrue();
    }
}
