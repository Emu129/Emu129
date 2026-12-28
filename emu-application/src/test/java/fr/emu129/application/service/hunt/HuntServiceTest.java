package fr.emu129.application.service.hunt;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.SplittableRandom;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedBreeds;
import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryCombatData;
import fr.emu129.application.fake.InMemoryHuntRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryItemTemplates;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryMonsterRepository;
import fr.emu129.application.fake.InMemoryNpcRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemorySpellbookRepository;
import fr.emu129.application.fake.InMemoryTeleporters;
import fr.emu129.application.fake.ManualFightScheduler;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.out.AllegianceNotification;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.FightNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PartyNotification;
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
import fr.emu129.domain.fight.FightPlaces;
import fr.emu129.domain.hunt.Hunt;
import fr.emu129.domain.hunt.HuntMark;
import fr.emu129.domain.hunt.HuntSearchStatus;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.UseAction;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPopulator;
import fr.emu129.domain.world.Orientation;

/** Les traques, de la recherche d'une cible au combat qui les règle. */
class HuntServiceTest {

    private static final int FIELD = 7410;
    private static final int FAR_AWAY = 7411;
    private static final int SAVE_POINT = 7400;
    private static final int BLANK = 7402;
    private static final int BOUND = 7400;

    private static final int HUNTER = 0;
    private static final int PREY = 1;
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
    private final ManualFightScheduler timers = new ManualFightScheduler();
    private final InMemorySpellbookRepository spellbooks = new InMemorySpellbookRepository();
    private final Progressions progressions = new Progressions(characters, presence, new FixedExperience(),
            new Spellbooks(spellbooks, new FixedBreeds()), inventories);
    private final Allegiances allegiances = new Allegiances(characters, presence, progressions, clock);
    private final InMemoryItemTemplates templates = new InMemoryItemTemplates().save(
            scroll(HuntService.ORDER_TEMPLATE), scroll(BLANK), scroll(BOUND), scroll(HuntService.PEVETON_TEMPLATE),
            scroll(HuntService.CONTRACT_PAPERS.getFirst()), scroll(HuntService.CONTRACT_PAPERS.getLast()));
    private final Gifts gifts = new Gifts(templates, inventories, new SplittableRandom(3));
    private final FightService fights = new FightService(presence, maps, new MapPopulations(
            new InMemoryNpcRepository(), monsters, new InMemoryTeleporters(), new MapPopulator(new SplittableRandom(1)),
            clock), new InMemoryCombatData(), monsters, inventories, spellbooks, lives, progressions, gifts,
            new Defeats(new Energies(characters, presence), new SavePoints(characters, new MapPosition(SAVE_POINT, 311)),
                    characters, presence, Optional.empty()),
            allegiances, new ManualFightScheduler(), Optional.empty(), clock, new SplittableRandom(2));
    private final InMemoryHuntRepository repository = new InMemoryHuntRepository();
    private final HuntService hunts = new HuntService(presence, maps, allegiances, repository, templates, inventories,
            gifts, progressions, timers, clock, new SplittableRandom(4));
    private final List<PlayerCharacter> players = new ArrayList<>();
    private final List<RecordingConnection> connections = new ArrayList<>();

    HuntServiceTest() {
        maps.saveAll(List.of(map(SAVE_POINT), map(FIELD), map(FAR_AWAY)));
        maps.placeFights(FIELD, new FightPlaces(List.of(200, 201, 202), List.of(250, 251, 252)));
        fights.settleHuntsWith(hunts);
        for (String name : List.of("Traqueur", "Proie", "Camarade", "Paysan")) {
            players.add(characters.add(new CharacterDraft(new AccountId(players.size() + 1), new CharacterName(name),
                    Breed.IOP, Gender.MALE, new Level(100), new Progress(FixedExperience.floorOf(100), 0, 0),
                    Colors.DEFAULT, new Kamas(0), new MapPosition(FIELD, 100 + players.size()))));
            connections.add(new RecordingConnection());
        }
        for (int i = 0; i < players.size(); i++) {
            enterGame.enterGame(players.get(i), connections.get(i));
        }
        enlist(HUNTER, Alignment.BONTA);
        enlist(PREY, Alignment.BRAKMAR);
        enlist(COMRADE, Alignment.BONTA);
        connections.forEach(connection -> connection.received().clear());
    }

    private static ItemTemplate scroll(int id) {
        return new ItemTemplate(id, "Parchemin " + id, 87, ItemSuperType.CONSUMABLE, 1, 1, 0, List.of());
    }

    private static GameMap map(int id) {
        return new GameMap(id, "v", "", 15, 17, new MapCoordinates(id - FIELD, 4, 1), "HhGaeaaaaa".repeat(479));
    }

    private void enlist(int index, Alignment side) {
        allegiances.join(id(index), side);
        allegiances.change(id(index), Allegiance::showingWings);
    }

    private CharacterId id(int index) {
        return players.get(index).id();
    }

    private OnlinePlayer online(int index) {
        return presence.find(id(index)).orElseThrow();
    }

    private <T extends GameNotification> List<T> received(int index, Class<T> type) {
        return connections.get(index).received().stream().filter(type::isInstance).map(type::cast).toList();
    }

    private List<HuntSearchStatus> statuses() {
        return received(HUNTER, AllegianceNotification.HuntSearchChanged.class).stream()
                .map(AllegianceNotification.HuntSearchChanged::after).toList();
    }

    private void assertTold(int index, String text) {
        assertThat(received(index, ChatNotification.Information.class)).extracting(ChatNotification.Information::text)
                .anyMatch(told -> told.contains(text));
    }

    private int count(int index, int templateId) {
        return inventories.of(id(index)).items().stream().filter(item -> item.template().id() == templateId)
                .mapToInt(Item::quantity).sum();
    }

    private void huntStarted() {
        hunts.search(id(HUNTER));
        hunts.accept(id(HUNTER));
        assertThat(hunts.current(id(HUNTER))).isPresent();
    }

    private void fight(int attacker, int target, int winner) {
        assertThat(fights.aggress(id(attacker), id(target))).isTrue();
        assertThat(fights.winFight(id(winner))).isTrue();
    }

    // ------------------------------------------------------------------ chercher

    @Test
    void aFoundTargetStartsTheHuntOnceAccepted() {
        hunts.search(id(HUNTER));
        assertThat(hunts.current(id(HUNTER))).isEmpty();
        hunts.accept(id(HUNTER));

        assertThat(statuses()).containsExactly(HuntSearchStatus.WAITING_FOR_TARGET, HuntSearchStatus.TARGET_FOUND,
                HuntSearchStatus.STARTED);
        assertThat(received(HUNTER, AllegianceNotification.HuntTargetChanged.class))
                .containsExactly(new AllegianceNotification.HuntTargetChanged(Optional.of(id(PREY))));
        assertThat(received(HUNTER, PartyNotification.CompassPointed.class)).hasSize(1);
        assertThat(count(HUNTER, HuntService.ORDER_TEMPLATE)).isEqualTo(HuntService.ORDERS_PER_CONTRACT);
        assertThat(count(HUNTER, HuntService.CONTRACT_PAPERS.getFirst())).isEqualTo(1);
        assertThat(received(PREY, AllegianceNotification.HuntTargetChanged.class)).as("the prey is not warned").isEmpty();

        connections.get(HUNTER).received().clear();
        hunts.enterGame(id(HUNTER));
        assertThat(received(HUNTER, AllegianceNotification.HuntTargetChanged.class)).hasSize(1);
    }

    @Test
    void theSearchGoesOnUntilAnEnemyShowsUp() {
        allegiances.change(id(PREY), Allegiance::hidingWings);
        hunts.search(id(HUNTER));
        assertTold(HUNTER, "La recherche continue");
        timers.runNext();
        assertThat(statuses()).containsExactly(HuntSearchStatus.WAITING_FOR_TARGET);

        allegiances.change(id(PREY), Allegiance::showingWings);
        timers.runNext();
        assertThat(statuses()).last().isEqualTo(HuntSearchStatus.TARGET_FOUND);
        allegiances.change(id(PREY), Allegiance::hidingWings);
        timers.runNext();
        assertThat(statuses()).as("the target is gone").last().isEqualTo(HuntSearchStatus.WAITING_FOR_TARGET);

        hunts.cancel(id(HUNTER));
        assertThat(statuses()).last().isEqualTo(HuntSearchStatus.LEFT);
        timers.runNext();
        assertThat(timers.delays()).as("nobody searches any more").isEmpty();
    }

    @Test
    void anOfferDoesNotWaitForever() {
        hunts.search(id(HUNTER));
        clock.advance(HuntService.OFFER_TIME);
        timers.runNext();
        hunts.accept(id(HUNTER));

        assertThat(statuses()).last().isEqualTo(HuntSearchStatus.TIMED_OUT);
        assertThat(hunts.current(id(HUNTER))).isEmpty();
    }

    @Test
    void aRefusedHunterLearnsWhy() {
        hunts.search(id(PEASANT));
        assertTold(PEASANT, "Seuls les citoyens");
        allegiances.change(id(COMRADE), Allegiance::hidingWings);
        hunts.search(id(COMRADE));
        assertTold(COMRADE, "Déployez vos ailes");

        huntStarted();
        clock.advance(Duration.ofMinutes(3));
        hunts.search(id(HUNTER));
        assertTold(HUNTER, "dans 7 min");
    }

    @Test
    void theSameTargetIsNotGivenTwiceInADay() {
        huntStarted();
        clock.advance(Hunt.CONTRACT_REST);
        hunts.search(id(HUNTER));
        assertTold(HUNTER, "Aucun ennemi");
        assertThat(hunts.current(id(HUNTER))).as("the running contract is kept").isPresent();

        assertThat(hunts.reset(id(HUNTER))).isTrue();
        assertThat(count(HUNTER, HuntService.ORDER_TEMPLATE)).isZero();
        assertThat(count(HUNTER, HuntService.CONTRACT_PAPERS.getFirst())).isZero();
        hunts.cancel(id(HUNTER));
        huntStarted();
        assertThat(count(HUNTER, HuntService.ORDER_TEMPLATE)).isEqualTo(HuntService.ORDERS_PER_CONTRACT);
    }

    // ------------------------------------------------------------------ régler le contrat

    @Test
    void theHunterIsPaidForHisPrey() {
        huntStarted();
        long before = progressions.find(id(HUNTER)).orElseThrow().progress().experience();
        fight(HUNTER, PREY, HUNTER);

        assertThat(count(HUNTER, HuntService.PEVETON_TEMPLATE)).isEqualTo(2);
        assertThat(count(HUNTER, HuntService.ORDER_TEMPLATE)).isZero();
        assertThat(inventories.kamasOf(id(HUNTER))).contains(new Kamas(2_000));
        assertThat(progressions.find(id(HUNTER)).orElseThrow().progress().experience()).isGreaterThan(before);
        assertThat(repository.findByHunter(id(HUNTER))).extracting(Hunt::outcome).containsExactly(Hunt.Outcome.WON);
        assertThat(received(HUNTER, FightNotification.FightEnded.class).getFirst().results())
                .filteredOn(FightNotification.FightResult::winner).singleElement().satisfies(result -> {
                    assertThat(result.reward().kamas()).isEqualTo(2_000);
                    assertThat(result.reward().experience()).isEqualTo(405_000);
                    assertThat(result.reward().items()).containsEntry(HuntService.PEVETON_TEMPLATE, 2);
                });
    }

    @Test
    void thePreyIsPaidWhenItSurvives() {
        huntStarted();
        fight(PREY, HUNTER, PREY);

        assertThat(received(PREY, FightNotification.HunterSurvived.class)).containsExactly(
                new FightNotification.HunterSurvived(players.get(HUNTER).name().value()));
        assertThat(count(PREY, HuntService.PEVETON_TEMPLATE)).isEqualTo(1);
        assertThat(count(HUNTER, HuntService.PEVETON_TEMPLATE)).isZero();
        assertThat(inventories.kamasOf(id(PREY))).contains(new Kamas(0));
        assertThat(repository.findByHunter(id(HUNTER))).extracting(Hunt::outcome).containsExactly(Hunt.Outcome.LOST);
    }

    @Test
    void anotherFightSettlesNothing() {
        huntStarted();
        fight(COMRADE, PREY, COMRADE);

        assertThat(count(COMRADE, HuntService.PEVETON_TEMPLATE)).isZero();
        assertThat(hunts.current(id(HUNTER))).isPresent();
    }

    // ------------------------------------------------------------------ les parchemins

    @Test
    void aBlankScrollKeepsTheNameOfAnEnemy() {
        UseAction.MarkTarget ten = new UseAction.MarkTarget(BOUND, 10);
        AtomicInteger used = new AtomicInteger();

        assertThat(hunts.mark(online(HUNTER), online(COMRADE), ten, used::incrementAndGet)).isFalse();
        assertTold(HUNTER, "camp ennemi");
        assertThat(used).hasValue(0);
        assertThat(hunts.mark(online(HUNTER), online(PREY), ten, used::incrementAndGet)).isTrue();
        assertThat(used).hasValue(1);
        assertThat(count(HUNTER, BOUND)).isEqualTo(10);
        assertThat(inventories.of(id(HUNTER)).items()).flatExtracting(Item::effects)
                .contains(new ItemEffect(HuntMark.NAME_EFFECT, 0, 0, "Proie"));
    }

    @Test
    void aBoundScrollShowsWhereTheEnemyIs() {
        presence.place(online(PREY).standingAt(new MapPosition(FAR_AWAY, 300), Orientation.SOUTH_EAST));
        AtomicInteger used = new AtomicInteger();

        assertThat(hunts.locate(online(HUNTER), "Proie", used::incrementAndGet)).isTrue();
        assertThat(received(HUNTER, PartyNotification.CompassPointed.class)).singleElement()
                .satisfies(pointed -> assertThat(pointed.position().x()).isEqualTo(1));
        assertTold(HUNTER, "Proie se trouve en [1, 4]");

        presence.remove(id(PREY));
        assertThat(hunts.locate(online(HUNTER), "Proie", used::incrementAndGet)).isFalse();
        assertThat(received(HUNTER, AllegianceNotification.HuntTargetNotFound.class)).hasSize(1);
        assertThat(used).as("a useless scroll is kept").hasValue(1);
    }
}
