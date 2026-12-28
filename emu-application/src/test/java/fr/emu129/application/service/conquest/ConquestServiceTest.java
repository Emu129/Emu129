package fr.emu129.application.service.conquest;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.stream.Stream;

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
import fr.emu129.application.fake.InMemorySpellbookRepository;
import fr.emu129.application.fake.InMemoryTeleporters;
import fr.emu129.application.fake.InMemoryVillageOwnerRepository;
import fr.emu129.application.fake.ManualFightScheduler;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.conquest.ConquestUseCase;
import fr.emu129.application.port.in.conquest.WorldSheet;
import fr.emu129.application.port.in.fight.FightUseCase;
import fr.emu129.application.port.out.AllegianceNotification;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.ConquestEvent.DefenceState;
import fr.emu129.application.port.out.ConquestEvent.Fate;
import fr.emu129.application.port.out.ConquestEvent.Refusal;
import fr.emu129.application.port.out.ConquestEvent;
import fr.emu129.application.port.out.FightFlagNotification;
import fr.emu129.application.port.out.FightNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.service.character.Allegiances;
import fr.emu129.application.service.character.Defeats;
import fr.emu129.application.service.character.Energies;
import fr.emu129.application.service.character.Lives;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.character.SavePoints;
import fr.emu129.application.service.character.Spellbooks;
import fr.emu129.application.service.fight.FightService;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.game.TeleportService;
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
import fr.emu129.domain.conquest.Prism;
import fr.emu129.domain.conquest.Territories;
import fr.emu129.domain.conquest.Village;
import fr.emu129.domain.conquest.VillageHeart;
import fr.emu129.domain.fight.FightPlaces;
import fr.emu129.domain.monster.FixedMonsterGroup;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.npc.Vision;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPopulator;
import fr.emu129.domain.world.Orientation;

/** La conquête de territoire avec les vrais combats : pose, attaque, défense, villages, bonus et voyages. */
class ConquestServiceTest {

    /** Sous-zones : une de chaque cité, trois plaines qui se suivent de l'une à l'autre, un village et sa dépendance. */
    private static final int BONTA_CITY = 1;
    private static final int BRAKMAR_CITY = 2;
    private static final int WHITE_PLAIN = 10;
    private static final int MIDDLE_PLAIN = 11;
    private static final int DARK_PLAIN = 12;
    private static final int VILLAGE = 20;
    private static final int VILLAGE_HOUSES = 21;
    private static final int NOWHERE = 99;

    private static final int WHITE_MAP = 7410;
    private static final int MIDDLE_MAP = 7411;
    private static final int DARK_MAP = 7412;
    private static final int VILLAGE_DOOR = 7420;
    private static final int HEART_ROOM = 7421;
    private static final int VILLAGE_SQUARE = 7422;
    private static final int ISLAND = 7499;
    private static final int SAVE_POINT = 7400;

    private static final int WHITE_GUARD = 504;
    private static final int DARK_GUARD = 507;
    private static final int WHITE_HEART = 283;
    private static final int DARK_HEART = 284;
    private static final int HEART_CELL = 300;
    private static final long PURSE = 1_000;

    private static final int WHITE_KNIGHT = 0;
    private static final int WHITE_SQUIRE = 1;
    private static final int DARK_KNIGHT = 2;
    private static final int DARK_SQUIRE = 3;
    private static final int PEASANT = 4;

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
    private final ManualFightScheduler scheduler = new ManualFightScheduler();
    private final InMemorySpellbookRepository spellbooks = new InMemorySpellbookRepository();
    private final Progressions progressions = new Progressions(characters, presence, new FixedExperience(),
            new Spellbooks(spellbooks, new FixedBreeds()), inventories);
    private final Allegiances allegiances = new Allegiances(characters, presence, progressions, clock);
    private final MapPopulations populations = new MapPopulations(new InMemoryNpcRepository(), monsters,
            new InMemoryTeleporters(), new MapPopulator(new SplittableRandom(1)), clock);
    private final FightService fights = new FightService(presence, maps, populations, new InMemoryCombatData(),
            monsters, inventories, spellbooks, lives, progressions,
            new Gifts(new InMemoryItemTemplates(), inventories, new SplittableRandom(3)),
            new Defeats(new Energies(characters, presence), new SavePoints(characters, new MapPosition(SAVE_POINT, 311)),
                    characters, presence, Optional.empty()),
            allegiances, scheduler, Optional.empty(), clock, new SplittableRandom(2));
    private final InMemoryPrismRepository repository = new InMemoryPrismRepository();
    private final InMemoryVillageOwnerRepository villageOwners = new InMemoryVillageOwnerRepository();
    private final Village village = new Village(VILLAGE,
            new VillageHeart(new MapPosition(HEART_ROOM, HEART_CELL), WHITE_HEART, DARK_HEART), VILLAGE_DOOR,
            Set.of(new MapPosition(VILLAGE_DOOR, 263)), new MapPosition(VILLAGE_SQUARE, 310),
            Alignment.BONTA);
    private final Territories territories = new Territories(
            Map.of(BONTA_CITY, 7, BRAKMAR_CITY, 11, WHITE_PLAIN, 0, MIDDLE_PLAIN, 0, DARK_PLAIN, 0, VILLAGE, 20,
                    VILLAGE_HOUSES, 20, NOWHERE, 42),
            Map.of(WHITE_PLAIN, Set.of(BONTA_CITY, MIDDLE_PLAIN), MIDDLE_PLAIN, Set.of(WHITE_PLAIN, DARK_PLAIN),
                    DARK_PLAIN, Set.of(MIDDLE_PLAIN, BRAKMAR_CITY), VILLAGE, Set.of(DARK_PLAIN)),
            List.of(village), Map.of(WHITE_GUARD, DARK_GUARD));
    private final Dominion dominion = new Dominion(repository, villageOwners, () -> territories, clock);
    private final Set<CharacterId> exchanging = new HashSet<>();
    private final VillageGates gates = new VillageGates(dominion, clock);
    private final ConquestService conquest = new ConquestService(presence, maps, dominion, gates, allegiances,
            fights.prismSieges(), inventories,
            new TeleportService(presence, maps, characters, new RecordingEventPublisher()), scheduler, clock,
            exchanging::contains);
    private final List<PlayerCharacter> players = new ArrayList<>();
    private final List<RecordingConnection> connections = new ArrayList<>();

    ConquestServiceTest() {
        maps.saveAll(List.of(map(SAVE_POINT, BONTA_CITY), map(WHITE_MAP, WHITE_PLAIN), map(MIDDLE_MAP, MIDDLE_PLAIN),
                map(DARK_MAP, DARK_PLAIN), map(VILLAGE_DOOR, VILLAGE), map(HEART_ROOM, VILLAGE),
                map(VILLAGE_SQUARE, VILLAGE_HOUSES), map(ISLAND, NOWHERE)));
        for (int mapId : List.of(WHITE_MAP, MIDDLE_MAP, DARK_MAP, HEART_ROOM)) {
            maps.placeFights(mapId, new FightPlaces(List.of(200, 201, 202), List.of(250, 251, 252)));
        }
        for (int prism : List.of(1097, 1111, 1112)) {
            monsters.saveMonsters(List.of(new MonsterTemplate(prism, "Prisme", 8102, "-1,-1,-1", List.of(1, 2, 3, 4, 5))));
        }
        for (int heart : List.of(WHITE_HEART, DARK_HEART)) {
            monsters.saveMonsters(List.of(new MonsterTemplate(heart, "Coeur", 1200, "-1,-1,-1", List.of(1))));
        }
        monsters.saveFixedGroups(List.of(new FixedMonsterGroup(village.heart().position(),
                List.of(new FixedMonsterGroup.Member(WHITE_HEART, 1, 1)), true)));
        fights.prismSieges().reportTo(conquest);
        fights.onMonstersDefeated((winner, defeated) -> conquest.monstersDefeated(winner, defeated.keySet()));
        fights.shieldMonstersWith(conquest::mayAttack);
        populations.replaceMonstersWith(conquest::guardOn);
        for (String name : List.of("Preux", "Page", "Sombre", "Acolyte", "Paysan")) {
            players.add(characters.add(new CharacterDraft(new AccountId(players.size() + 1), new CharacterName(name),
                    Breed.IOP, Gender.MALE, new Level(20), new Progress(0, 0, 0), Colors.DEFAULT, new Kamas(PURSE),
                    new MapPosition(WHITE_MAP, 100 + players.size()))));
            connections.add(new RecordingConnection());
        }
        for (int i = 0; i < players.size(); i++) {
            enterGame.enterGame(players.get(i), connections.get(i));
        }
        enlist(WHITE_KNIGHT, Alignment.BONTA, 2000);
        enlist(WHITE_SQUIRE, Alignment.BONTA, 0);
        enlist(DARK_KNIGHT, Alignment.BRAKMAR, 2000);
        enlist(DARK_SQUIRE, Alignment.BRAKMAR, 0);
        clock.advance(Duration.ofMinutes(5));
        goTo(DARK_KNIGHT, ISLAND);
        goTo(DARK_SQUIRE, ISLAND);
        goTo(PEASANT, ISLAND);
        forgetMessages();
    }

    private static GameMap map(int id, int subArea) {
        return new GameMap(id, "v", "", 15, 17, new MapCoordinates(id - WHITE_MAP, 0, subArea),
                "HhGaeaaaaa".repeat(479));
    }

    private void enlist(int index, Alignment side, int honour) {
        allegiances.join(id(index), side);
        allegiances.change(id(index), current -> current.gainingHonour(honour));
    }

    private CharacterId id(int index) {
        return players.get(index).id();
    }

    private void goTo(int index, int mapId) {
        presence.place(presence.find(id(index)).orElseThrow().standingAt(new MapPosition(mapId, 300 + index),
                Orientation.SOUTH_EAST));
    }

    private void forgetMessages() {
        connections.forEach(connection -> connection.received().clear());
    }

    private <T extends GameNotification> List<T> received(int index, Class<T> type) {
        return connections.get(index).received().stream().filter(type::isInstance).map(type::cast).toList();
    }

    private <T extends ConquestEvent> List<T> events(int index, Class<T> type) {
        return received(index, AllegianceNotification.ConquestChanged.class).stream()
                .map(AllegianceNotification.ConquestChanged::event).filter(type::isInstance).map(type::cast).toList();
    }

    private void assertRefused(int index, Refusal reason) {
        assertThat(events(index, ConquestEvent.Refused.class)).last()
                .isEqualTo(new ConquestEvent.Refused(reason));
    }

    /** Bonta tient le village, puis la plaine blanche. */
    private Prism whitePlainTaken() {
        goTo(WHITE_KNIGHT, VILLAGE_SQUARE);
        assertThat(conquest.grant(id(WHITE_KNIGHT), Alignment.BONTA)).isTrue();
        goTo(WHITE_KNIGHT, WHITE_MAP);
        assertThat(conquest.place(id(WHITE_KNIGHT))).isTrue();
        return dominion.prismOf(WHITE_PLAIN).orElseThrow();
    }

    /** Brâkmar tient aussi la plaine du milieu, et peut attaquer la blanche. */
    private Prism whitePlainThreatened() {
        Prism prism = whitePlainTaken();
        goTo(DARK_KNIGHT, MIDDLE_MAP);
        assertThat(conquest.grant(id(DARK_KNIGHT), Alignment.BRAKMAR)).isTrue();
        clock.advance(Prism.PROTECTION);
        for (int index : List.of(WHITE_KNIGHT, WHITE_SQUIRE)) {
            goTo(index, VILLAGE_SQUARE);
        }
        goTo(DARK_KNIGHT, WHITE_MAP);
        forgetMessages();
        return prism;
    }

    private Prism whitePlainAttacked() {
        Prism prism = whitePlainThreatened();
        assertThat(conquest.attack(id(DARK_KNIGHT), prism.id().actorId())).isTrue();
        return prism;
    }

    private int honourOf(int index) {
        return allegiances.of(id(index)).honour();
    }

    // ------------------------------------------------------------------ poser

    @Test
    void aPrismGivesTheZoneToItsSideAndEveryoneLearnsIt() {
        whitePlainTaken();

        assertThat(received(WHITE_SQUIRE, AllegianceNotification.PrismAppeared.class)).singleElement()
                .satisfies(shown -> assertThat(shown.prism().alignment()).isEqualTo(Alignment.BONTA));
        assertThat(events(PEASANT, ConquestEvent.ZonesChanged.class)).containsExactly(
                new ConquestEvent.ZonesChanged(VILLAGE, List.of(VILLAGE_HOUSES), Alignment.BONTA, false),
                new ConquestEvent.ZonesChanged(WHITE_PLAIN, List.of(), Alignment.BONTA, false));
        assertThat(conquest.prismsAround(id(WHITE_KNIGHT))).hasSize(1);
        assertThat(conquest.enterGame(id(PEASANT))).containsEntry(BONTA_CITY, Alignment.BONTA)
                .containsEntry(BRAKMAR_CITY, Alignment.BRAKMAR).containsEntry(WHITE_PLAIN, Alignment.BONTA)
                .containsEntry(VILLAGE_HOUSES, Alignment.BONTA).containsEntry(MIDDLE_PLAIN, Alignment.NEUTRAL)
                .doesNotContainKey(NOWHERE);
        assertThat(new Dominion(repository, villageOwners, () -> territories, clock).ownerOf(WHITE_PLAIN))
                .as("kept by the save").isEqualTo(Alignment.BONTA);
    }

    @Test
    void placingAPrismIsRefusedWithTheReasonOfTheClient() {
        assertThat(conquest.place(id(PEASANT))).isFalse();
        assertRefused(PEASANT, Refusal.RANK_TOO_LOW);
        conquest.place(id(WHITE_SQUIRE));
        assertRefused(WHITE_SQUIRE, Refusal.RANK_TOO_LOW);
        goTo(DARK_KNIGHT, DARK_MAP);
        conquest.place(id(DARK_KNIGHT));
        assertRefused(DARK_KNIGHT, Refusal.NOT_ENOUGH_VILLAGES);
        goTo(DARK_KNIGHT, ISLAND);
        goTo(WHITE_KNIGHT, MIDDLE_MAP);
        conquest.place(id(WHITE_KNIGHT));
        assertRefused(WHITE_KNIGHT, Refusal.FORBIDDEN_ZONE);
        whitePlainTaken();
        conquest.place(id(WHITE_KNIGHT));
        assertRefused(WHITE_KNIGHT, Refusal.ALREADY_A_PRISM);
        goTo(WHITE_KNIGHT, DARK_MAP);
        conquest.place(id(WHITE_KNIGHT));
        assertThat(dominion.prismOf(DARK_PLAIN)).as("the village touches it").isEmpty();
        assertRefused(WHITE_KNIGHT, Refusal.FORBIDDEN_ZONE);
        goTo(WHITE_KNIGHT, VILLAGE_DOOR);
        conquest.place(id(WHITE_KNIGHT));
        assertRefused(WHITE_KNIGHT, Refusal.FORBIDDEN_ZONE);
        goTo(WHITE_KNIGHT, MIDDLE_MAP);
        goTo(DARK_KNIGHT, MIDDLE_MAP);
        goTo(DARK_SQUIRE, MIDDLE_MAP);
        conquest.place(id(WHITE_KNIGHT));
        assertRefused(WHITE_KNIGHT, Refusal.TOO_MANY_ENEMIES_TO_PLACE);
        allegiances.change(id(WHITE_KNIGHT), current -> current.gainingDisgrace(1));
        conquest.place(id(WHITE_KNIGHT));
        assertRefused(WHITE_KNIGHT, Refusal.DISGRACED);
    }

    @Test
    void wingsMustHaveBeenShownForAWhile() {
        whitePlainTaken();
        goTo(WHITE_KNIGHT, MIDDLE_MAP);
        allegiances.showWings(id(WHITE_KNIGHT), false);
        allegiances.showWings(id(WHITE_KNIGHT), true);
        conquest.place(id(WHITE_KNIGHT));
        assertRefused(WHITE_KNIGHT, Refusal.WINGS_TOO_RECENT);
        clock.advance(ConquestService.WINGS_TIME);
        assertThat(conquest.place(id(WHITE_KNIGHT))).isTrue();
    }

    // ------------------------------------------------------------------ attaquer et défendre

    @Test
    void attackingIsRefusedWithTheReasonOfTheClient() {
        Prism prism = whitePlainTaken();
        int actor = prism.id().actorId();
        assertThat(conquest.attack(id(WHITE_SQUIRE), actor)).as("his own side").isFalse();
        goTo(DARK_KNIGHT, WHITE_MAP);
        assertThat(conquest.attack(id(DARK_KNIGHT), actor)).isFalse();
        assertRefused(DARK_KNIGHT, Refusal.PROTECTED_PRISM);
        clock.advance(Prism.PROTECTION);
        conquest.attack(id(DARK_KNIGHT), actor);
        assertRefused(DARK_KNIGHT, Refusal.TOO_FAR);
        goTo(DARK_KNIGHT, MIDDLE_MAP);
        conquest.grant(id(DARK_KNIGHT), Alignment.BRAKMAR);
        goTo(DARK_KNIGHT, WHITE_MAP);
        conquest.attack(id(DARK_KNIGHT), actor);
        assertRefused(DARK_KNIGHT, Refusal.TOO_MANY_ENEMIES_TO_ATTACK);
        goTo(PEASANT, WHITE_MAP);
        assertThat(conquest.attack(id(PEASANT), actor)).as("no side").isFalse();
    }

    @Test
    void anUndefendedPrismFallsAndFreesTheZone() {
        Prism prism = whitePlainAttacked();
        int before = honourOf(DARK_KNIGHT);
        assertThat(events(WHITE_SQUIRE, ConquestEvent.PrismAlert.class)).singleElement()
                .satisfies(alert -> assertThat(alert.fate()).isEqualTo(Fate.ATTACKED));
        assertThat(events(DARK_SQUIRE, ConquestEvent.PrismAlert.class)).isEmpty();
        assertThat(conquest.prismsAround(id(DARK_KNIGHT))).as("he fights").isEmpty();

        scheduler.runNext();
        assertThat(received(DARK_KNIGHT, FightNotification.FightStarted.class)).hasSize(1);
        assertThat(fights.winFight(id(DARK_KNIGHT))).isTrue();

        assertThat(honourOf(DARK_KNIGHT) - before).isEqualTo(ConquestService.VICTORY_HONOUR);
        assertThat(received(DARK_KNIGHT, FightNotification.FightEnded.class)).singleElement().satisfies(ended ->
                assertThat(ended.results()).anySatisfy(line -> assertThat(line.honour()).isPresent()));
        assertThat(dominion.prismOf(WHITE_PLAIN)).isEmpty();
        assertThat(repository.findAll()).noneMatch(kept -> kept.id().equals(prism.id()));
        assertThat(events(WHITE_SQUIRE, ConquestEvent.PrismAlert.class)).last()
                .satisfies(alert -> assertThat(alert.fate()).isEqualTo(Fate.DIED));
        assertThat(events(PEASANT, ConquestEvent.ZonesChanged.class)).last().isEqualTo(
                new ConquestEvent.ZonesChanged(WHITE_PLAIN, List.of(), Alignment.NEUTRAL, true));
    }

    @Test
    void defendersEnrolFromTheZoneAndSaveThePrism() {
        Prism prism = whitePlainThreatened();
        conquest.watchPrism(id(WHITE_KNIGHT));
        assertThat(events(WHITE_KNIGHT, ConquestEvent.DefenceShown.class)).last()
                .satisfies(shown -> assertThat(shown.state()).as("a village has no prism")
                        .isEqualTo(DefenceState.NO_PRISM));
        conquest.attack(id(DARK_KNIGHT), prism.id().actorId());
        maps.saveAll(List.of(map(7450, WHITE_PLAIN)));
        goTo(WHITE_KNIGHT, 7450);
        goTo(WHITE_SQUIRE, 7450);
        conquest.watchPrism(id(WHITE_KNIGHT));
        assertThat(events(WHITE_KNIGHT, ConquestEvent.DefenceShown.class)).last()
                .satisfies(shown -> assertThat(shown.state()).isEqualTo(DefenceState.RECRUITING));
        conquest.defend(id(WHITE_KNIGHT));
        conquest.defend(id(WHITE_SQUIRE));
        assertThat(events(WHITE_KNIGHT, ConquestEvent.DefendersShown.class)).filteredOn(shown ->
                !shown.defenders().isEmpty()).hasSize(2).allMatch(shown -> !shown.reservists());
        conquest.stopDefending(id(WHITE_SQUIRE));
        assertThat(events(WHITE_KNIGHT, ConquestEvent.DefenderGone.class)).hasSize(1);
        int before = honourOf(WHITE_KNIGHT);

        scheduler.runNext();
        assertThat(fights.isFighting(id(WHITE_KNIGHT))).isTrue();
        assertThat(fights.isFighting(id(WHITE_SQUIRE))).isFalse();
        assertThat(events(WHITE_KNIGHT, ConquestEvent.DefenceShown.class)).last()
                .satisfies(shown -> assertThat(shown.state()).isEqualTo(DefenceState.FIGHTING));
        scheduler.runLatest();
        int attackerHonour = honourOf(DARK_KNIGHT);
        assertThat(fights.winFight(id(WHITE_KNIGHT))).isTrue();

        assertThat(honourOf(WHITE_KNIGHT) - before).isEqualTo(ConquestService.DEFENCE_HONOUR);
        assertThat(attackerHonour - honourOf(DARK_KNIGHT)).as("one percent").isEqualTo(attackerHonour / 100);
        assertThat(presence.find(id(WHITE_KNIGHT)).orElseThrow().mapId()).as("back home").isEqualTo(7450);
        assertThat(dominion.prismOf(WHITE_PLAIN)).hasValueSatisfying(saved ->
                assertThat(saved.honour()).isEqualTo(ConquestService.PRISM_HONOUR));
        assertThat(conquest.defenceHonourOf(id(WHITE_KNIGHT), 100)).as("only once an hour").isZero();
        assertThat(events(WHITE_KNIGHT, ConquestEvent.NoHonourThisTime.class)).hasSize(1);
    }

    @Test
    void theExtraDefenderWaitsAndMayExchangeHisPlace() {
        Prism prism = whitePlainAttacked();
        List<Integer> guards = List.of(WHITE_SQUIRE, WHITE_KNIGHT, PEASANT);
        enlist(PEASANT, Alignment.BONTA, 0);
        guards.forEach(index -> {
            goTo(index, WHITE_MAP);
            conquest.defend(id(index));
        });
        assertThat(fights.prismSieges().siegeOf(prism.id()).orElseThrow()).satisfies(report -> {
            assertThat(report.defenders()).extracting(defender -> defender.id())
                    .containsExactly(id(WHITE_SQUIRE), id(WHITE_KNIGHT));
            assertThat(report.reservists()).extracting(defender -> defender.id()).containsExactly(id(PEASANT));
        });

        conquest.exchangePlaces(id(PEASANT), id(WHITE_KNIGHT));
        assertRefused(PEASANT, Refusal.PLACE_KEPT);
        conquest.exchangePlaces(id(WHITE_KNIGHT), id(PEASANT));
        assertThat(fights.prismSieges().siegeOf(prism.id()).orElseThrow().reservists())
                .extracting(defender -> defender.id()).containsExactly(id(WHITE_KNIGHT));
        conquest.exchangePlaces(id(WHITE_KNIGHT), id(PEASANT));
        assertThat(fights.prismSieges().siegeOf(prism.id()).orElseThrow().reservists())
                .extracting(defender -> defender.id()).containsExactly(id(PEASANT));

        exchanging.add(id(WHITE_SQUIRE));
        scheduler.runNext();
        assertThat(fights.isFighting(id(WHITE_SQUIRE))).as("busy trading").isFalse();
        assertThat(fights.isFighting(id(PEASANT))).as("the reservist replaces him").isTrue();
    }

    @Test
    void theOtherSideCannotJoinTheAttack() {
        whitePlainAttacked();
        goTo(WHITE_SQUIRE, WHITE_MAP);
        goTo(DARK_SQUIRE, WHITE_MAP);
        fights.showFightsOnMap(id(DARK_SQUIRE));
        FightFlagNotification.FightFlagShown flags = received(DARK_SQUIRE, FightFlagNotification.FightFlagShown.class).getFirst();
        long attackers = flags.flags().getFirst().leaderId();

        assertThat(fights.joinFight(id(WHITE_SQUIRE), flags.fightId(), attackers)).isEqualTo(FightUseCase.Joining.REFUSED);
        assertThat(fights.joinFight(id(DARK_SQUIRE), flags.fightId(), attackers)).isEqualTo(FightUseCase.Joining.JOINED);
    }

    // ------------------------------------------------------------------ villages

    @Test
    void aVillageBelongsToItsFounderUntilItIsTaken() {
        assertThat(dominion.ownerOf(VILLAGE_HOUSES)).isEqualTo(Alignment.BONTA);
        InMemoryPrismRepository oldSave = new InMemoryPrismRepository();
        oldSave.add(VILLAGE, Alignment.BRAKMAR, village.heart().position(), clock.instant());
        Dominion fromOldSave = new Dominion(oldSave, villageOwners, () -> territories, clock);
        assertThat(fromOldSave.ownerOf(VILLAGE)).as("a village has no prism").isEqualTo(Alignment.BONTA);
        assertThat(fromOldSave.prismOf(VILLAGE)).isEmpty();

        goTo(WHITE_KNIGHT, VILLAGE_SQUARE);
        assertThat(conquest.grant(id(WHITE_KNIGHT), Alignment.NEUTRAL)).isFalse();
        assertThat(dominion.ownerOf(VILLAGE)).isEqualTo(Alignment.BONTA);
    }

    @Test
    void aVillageIsClosedToEnemiesUntilItsGuardsFall() {
        whitePlainTaken();
        MapPosition door = new MapPosition(VILLAGE_DOOR, 263);
        MapPosition beyond = new MapPosition(VILLAGE_DOOR, 353);
        MapPosition entry = new MapPosition(VILLAGE_DOOR, 338);
        MapPosition room = new MapPosition(HEART_ROOM, 400);
        assertThat(conquest.mayPass(id(WHITE_KNIGHT), door, beyond)).isTrue();
        assertThat(conquest.mayPass(id(DARK_KNIGHT), door, beyond)).isFalse();
        assertThat(conquest.mayPass(id(DARK_KNIGHT), entry, room)).isFalse();
        assertThat(conquest.mayPass(id(DARK_KNIGHT), room, entry)).as("leaving is always allowed").isTrue();
        assertThat(received(DARK_KNIGHT, ChatNotification.Information.class)).hasSize(2);

        goTo(DARK_KNIGHT, VILLAGE_DOOR);
        conquest.monstersDefeated(id(DARK_KNIGHT), Set.of(31));
        assertThat(conquest.mayPass(id(DARK_KNIGHT), door, beyond)).as("no guard among them").isFalse();
        conquest.monstersDefeated(id(DARK_KNIGHT), Set.of(WHITE_GUARD));
        assertThat(conquest.mayPass(id(DARK_KNIGHT), door, beyond)).isTrue();
        assertThat(conquest.mayPass(id(DARK_KNIGHT), entry, room)).isFalse();
        clock.advance(VillageGates.DOOR_TIME);
        assertThat(conquest.mayPass(id(DARK_KNIGHT), door, beyond)).isFalse();
        assertThat(conquest.mayPass(id(DARK_KNIGHT), entry, room)).isTrue();
        clock.advance(VillageGates.HEART_TIME);
        assertThat(conquest.mayPass(id(DARK_KNIGHT), entry, room)).isFalse();
    }

    @Test
    void aFortuneTellerSeesWhoHoldsAVillageAndWhetherItsPrismIsWithinReach() {
        FortuneTelling fortunes = new FortuneTelling(populations, dominion, gates);
        assertThat(sights(fortunes)).containsExactly(Vision.Sight.VILLAGE_OF_BONTA, Vision.Sight.PRISM_OUT_OF_REACH);

        goTo(DARK_KNIGHT, VILLAGE_DOOR);
        conquest.monstersDefeated(id(DARK_KNIGHT), Set.of(WHITE_GUARD));
        clock.advance(VillageGates.DOOR_TIME);
        assertThat(sights(fortunes)).containsExactly(Vision.Sight.VILLAGE_OF_BONTA, Vision.Sight.PRISM_WITHIN_REACH);
    }

    private static List<Vision.Sight> sights(FortuneTelling fortunes) {
        return Stream.of(Vision.Sight.VILLAGE_OF_BONTA, Vision.Sight.VILLAGE_OF_BRAKMAR,
                        Vision.Sight.PRISM_WITHIN_REACH, Vision.Sight.PRISM_OUT_OF_REACH)
                .filter(sight -> fortunes.sees(new Vision(sight, VILLAGE, 0))).toList();
    }

    /** Attaque le cœur du village depuis la case d'à côté. */
    private boolean attackHeart(int index) {
        goTo(index, HEART_ROOM);
        presence.place(presence.find(id(index)).orElseThrow().standingAt(new MapPosition(HEART_ROOM, HEART_CELL),
                Orientation.SOUTH_EAST));
        populations.of(maps.findById(HEART_ROOM).orElseThrow());
        return fights.engageMonsters(id(index));
    }

    private List<Integer> monstersInTheHeartRoom() {
        return populations.of(maps.findById(HEART_ROOM).orElseThrow()).monsterGroups().stream()
                .flatMap(group -> group.members().stream()).map(member -> member.monster().id()).toList();
    }

    @Test
    void aVillageChangesSideWithItsHeartAndItsGuards() {
        whitePlainTaken();
        VillageGuards guards = new VillageGuards(populations, maps, presence, dominion);
        conquest.onVillageTaken(guards::relieve);
        assertThat(conquest.guardOn(VILLAGE_DOOR, DARK_GUARD)).isEqualTo(WHITE_GUARD);
        assertThat(conquest.prismsAround(id(WHITE_KNIGHT))).hasSize(1);
        assertThat(attackHeart(WHITE_SQUIRE)).as("the heart of his own side").isFalse();
        assertThat(attackHeart(PEASANT)).as("no side").isFalse();
        assertThat(conquest.prismsAround(id(PEASANT))).as("no prism in a village").isEmpty();

        assertThat(attackHeart(DARK_KNIGHT)).isTrue();
        fights.winFight(id(DARK_KNIGHT));

        assertThat(dominion.ownerOf(VILLAGE_HOUSES)).isEqualTo(Alignment.BRAKMAR);
        assertThat(villageOwners.findAll()).containsExactly(Map.entry(VILLAGE, Alignment.BRAKMAR));
        assertThat(dominion.prismOf(VILLAGE)).isEmpty();
        assertThat(monstersInTheHeartRoom()).containsExactly(DARK_HEART);
        clock.advance(Duration.ofHours(1));
        scheduler.runNext();
        assertThat(monstersInTheHeartRoom()).as("the defeated heart does not return").containsExactly(DARK_HEART);
        assertThat(attackHeart(DARK_SQUIRE)).as("it now beats for his side").isFalse();
        assertThat(conquest.guardOn(VILLAGE_DOOR, WHITE_GUARD)).isEqualTo(DARK_GUARD);
        assertThat(conquest.guardOn(VILLAGE_DOOR, 31)).isEqualTo(31);
        assertThat(conquest.arrivalIn(id(DARK_KNIGHT), VILLAGE)).contains(village.arrival());
        assertThat(conquest.arrivalIn(id(WHITE_KNIGHT), VILLAGE)).isEmpty();
        assertRefused(WHITE_KNIGHT, Refusal.HOSTILE_DESTINATION);
    }

    @Test
    void anUntakenHeartReturnsAndOnlyAnEnemyWinsTheVillage() {
        goTo(WHITE_SQUIRE, HEART_ROOM);
        conquest.monstersDefeated(id(WHITE_SQUIRE), Set.of(WHITE_HEART));
        goTo(PEASANT, HEART_ROOM);
        conquest.monstersDefeated(id(PEASANT), Set.of(WHITE_HEART));
        goTo(DARK_SQUIRE, HEART_ROOM);
        conquest.monstersDefeated(id(DARK_SQUIRE), Set.of(DARK_HEART));
        assertThat(dominion.ownerOf(VILLAGE)).isEqualTo(Alignment.BONTA);
        assertThat(villageOwners.findAll()).isEmpty();
        conquest.monstersDefeated(id(DARK_SQUIRE), Set.of(WHITE_HEART));
        assertThat(dominion.ownerOf(VILLAGE)).isEqualTo(Alignment.BRAKMAR);
    }

    @Test
    void bothSidesFollowTheAttackOfAVillage() {
        whitePlainTaken();
        goTo(DARK_KNIGHT, VILLAGE_DOOR);
        forgetMessages();

        conquest.monstersDefeated(id(DARK_KNIGHT), Set.of(WHITE_GUARD));
        assertNews(WHITE_SQUIRE, ConquestEvent.VillageNews.UNDER_ATTACK);
        assertNews(DARK_SQUIRE, ConquestEvent.VillageNews.ALLIES_ATTACKING);
        clock.advance(VillageGates.DOOR_TIME);
        scheduler.runNext();
        assertNews(WHITE_SQUIRE, ConquestEvent.VillageNews.HEART_EXPOSED);
        assertNews(DARK_SQUIRE, ConquestEvent.VillageNews.HEART_WITHIN_REACH);
        clock.advance(VillageGates.HEART_TIME);
        scheduler.runNext();
        assertNews(WHITE_SQUIRE, ConquestEvent.VillageNews.HEART_CLOSED);
        assertThat(events(DARK_SQUIRE, ConquestEvent.VillageStruggle.class)).hasSize(2);
        assertThat(events(PEASANT, ConquestEvent.VillageStruggle.class)).isEmpty();
    }

    private void assertNews(int index, ConquestEvent.VillageNews news) {
        assertThat(events(index, ConquestEvent.VillageStruggle.class)).last()
                .isEqualTo(new ConquestEvent.VillageStruggle(news, 20));
    }

    @Test
    void theDefeatedAreThrownOutOfTheVillage() {
        whitePlainTaken();
        fights.onBackOnMap(conquest::fightEnded);
        goTo(DARK_KNIGHT, HEART_ROOM);
        assertThat(attackHeart(DARK_KNIGHT)).isTrue();
        goTo(WHITE_KNIGHT, VILLAGE_SQUARE);
        goTo(WHITE_SQUIRE, VILLAGE_SQUARE);
        goTo(PEASANT, VILLAGE_SQUARE);
        presence.place(presence.find(id(WHITE_SQUIRE)).orElseThrow().inFight(true));
        fights.winFight(id(DARK_KNIGHT));

        assertThat(mapOf(WHITE_KNIGHT)).as("put outside").isEqualTo(VILLAGE_DOOR);
        assertThat(events(WHITE_KNIGHT, ConquestEvent.ExpelledFromVillage.class))
                .containsExactly(new ConquestEvent.ExpelledFromVillage(false));
        assertThat(mapOf(PEASANT)).as("no side").isEqualTo(VILLAGE_SQUARE);
        assertThat(mapOf(DARK_KNIGHT)).as("the conqueror").isEqualTo(HEART_ROOM);

        assertThat(mapOf(WHITE_SQUIRE)).as("his fight goes on").isEqualTo(VILLAGE_SQUARE);
        presence.place(presence.find(id(WHITE_SQUIRE)).orElseThrow().inFight(false));
        conquest.fightEnded(id(WHITE_SQUIRE));
        assertThat(mapOf(WHITE_SQUIRE)).isEqualTo(VILLAGE_DOOR);
        assertThat(events(WHITE_SQUIRE, ConquestEvent.ExpelledFromVillage.class)).containsExactly(
                new ConquestEvent.ExpelledFromVillage(true), new ConquestEvent.ExpelledFromVillage(false));
    }

    private int mapOf(int index) {
        return presence.find(id(index)).orElseThrow().mapId();
    }

    // ------------------------------------------------------------------ ce que valent les zones

    @Test
    void zonesPayThoseWhoShowTheirWings() {
        whitePlainTaken();

        assertThat(conquest.bonusesOf(id(WHITE_KNIGHT))).as("half of the world")
                .isEqualTo(new ConquestUseCase.Bonuses(4, 1, 4));
        assertThat(conquest.percentFor(id(WHITE_KNIGHT))).isEqualTo(4);
        goTo(DARK_KNIGHT, WHITE_MAP);
        assertThat(conquest.percentFor(id(DARK_KNIGHT))).isEqualTo(-4);
        goTo(DARK_KNIGHT, MIDDLE_MAP);
        assertThat(conquest.percentFor(id(DARK_KNIGHT))).as("nobody owns it").isZero();
        assertThat(conquest.balanceOf(id(WHITE_KNIGHT))).isEqualTo(new ConquestUseCase.Balance(50, 100));
        allegiances.showWings(id(WHITE_KNIGHT), false);
        assertThat(conquest.percentFor(id(WHITE_KNIGHT))).isZero();
        assertThat(conquest.bonusesOf(id(PEASANT))).isEqualTo(new ConquestUseCase.Bonuses(0, 0, 0));
    }

    @Test
    void theWorldIsShownAndKeptUpToDate() {
        whitePlainThreatened();
        WorldSheet world = conquest.watchWorld(id(WHITE_SQUIRE));
        assertThat(world.owned()).isEqualTo(2);
        assertThat(world.possible()).isEqualTo(Territories.PER_VILLAGE);
        assertThat(world.ownedVillages()).isEqualTo(1);
        assertThat(world.zones()).hasSize(4).filteredOn(WorldSheet.Zone::attackable)
                .extracting(WorldSheet.Zone::subAreaId).containsExactly(WHITE_PLAIN, MIDDLE_PLAIN, VILLAGE);
        assertThat(world.villages()).singleElement().satisfies(sheet -> {
            assertThat(sheet.areaId()).as("the client names it after its area").isEqualTo(20);
            assertThat(sheet.doorOpen()).isFalse();
        });

        conquest.attack(id(DARK_KNIGHT), dominion.prismOf(WHITE_PLAIN).orElseThrow().id().actorId());
        assertThat(events(WHITE_SQUIRE, ConquestEvent.WorldChanged.class)).last().satisfies(changed ->
                assertThat(changed.world().zones()).filteredOn(WorldSheet.Zone::fighting).hasSize(1));
        conquest.leaveGame(id(WHITE_SQUIRE));
        forgetMessages();
        scheduler.runNext();
        fights.winFight(id(DARK_KNIGHT));
        assertThat(events(WHITE_SQUIRE, ConquestEvent.WorldChanged.class)).isEmpty();
    }

    // ------------------------------------------------------------------ voyager

    @Test
    void prismsOfOneSideLeadToEachOther() {
        Prism here = whitePlainTaken();
        int actor = here.id().actorId();
        assertThat(conquest.openTravel(id(WHITE_KNIGHT), actor).orElseThrow().costs()).as("no way to a village").isEmpty();
        goTo(WHITE_KNIGHT, DARK_MAP);
        assertThat(conquest.grant(id(WHITE_KNIGHT), Alignment.BONTA)).isTrue();
        goTo(WHITE_KNIGHT, WHITE_MAP);
        ConquestUseCase.PrismMenu menu = conquest.openTravel(id(WHITE_KNIGHT), actor).orElseThrow();
        assertThat(menu.costs()).containsExactly(Map.entry(DARK_MAP, 2 * ConquestService.COST_PER_MAP));

        assertThat(conquest.travel(id(WHITE_KNIGHT), HEART_ROOM)).isEmpty();
        assertThat(conquest.travel(id(WHITE_KNIGHT), DARK_MAP)).isPresent();
        assertThat(inventories.kamasOf(id(WHITE_KNIGHT)).orElseThrow().amount()).isEqualTo(PURSE - 20);
        assertThat(conquest.nearestPrismOf(id(WHITE_KNIGHT))).map(MapPosition::mapId).contains(DARK_MAP);

        goTo(DARK_KNIGHT, WHITE_MAP);
        assertThat(conquest.openTravel(id(DARK_KNIGHT), actor)).isEmpty();
        assertRefused(DARK_KNIGHT, Refusal.FOREIGN_PRISM);
        assertThat(conquest.nearestPrismOf(id(DARK_KNIGHT))).isEmpty();
        allegiances.change(id(WHITE_SQUIRE), Allegiance::hidingWings);
        assertThat(conquest.openTravel(id(WHITE_SQUIRE), actor)).isEmpty();
        assertRefused(WHITE_SQUIRE, Refusal.WINGS_HIDDEN);
    }

    // ------------------------------------------------------------------ console

    @Test
    void aGameMasterChangesTheZoneWithoutFighting() {
        goTo(WHITE_KNIGHT, ISLAND);
        assertThat(conquest.grant(id(WHITE_KNIGHT), Alignment.BONTA)).isFalse();
        assertThat(conquest.stateOf(id(WHITE_KNIGHT))).isEmpty();
        whitePlainTaken();
        assertThat(conquest.stateOf(id(WHITE_KNIGHT)).orElseThrow().protectedNow()).isTrue();
        assertThat(conquest.liftProtection(id(WHITE_KNIGHT))).isTrue();
        assertThat(conquest.stateOf(id(WHITE_KNIGHT)).orElseThrow().protectedNow()).isFalse();
        assertThat(conquest.openGates(id(WHITE_KNIGHT))).as("no village here").isFalse();
        assertThat(conquest.grant(id(WHITE_KNIGHT), Alignment.NEUTRAL)).isTrue();
        assertThat(dominion.prismOf(WHITE_PLAIN)).isEmpty();
        goTo(WHITE_KNIGHT, VILLAGE_SQUARE);
        assertThat(conquest.openGates(id(WHITE_KNIGHT))).isTrue();
        assertThat(conquest.openGates(id(WHITE_KNIGHT))).as("already open").isFalse();
        assertThat(conquest.liftProtection(id(WHITE_KNIGHT))).as("a village has no prism").isFalse();
    }
}
