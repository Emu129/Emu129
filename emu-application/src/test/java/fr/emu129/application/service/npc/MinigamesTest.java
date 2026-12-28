package fr.emu129.application.service.npc;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryItemTemplates;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.game.TeleportResult;
import fr.emu129.application.port.in.npc.DialogStep;
import fr.emu129.application.port.out.JackpotRepository;
import fr.emu129.application.service.character.Lives;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.game.TeleportService;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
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
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.npc.Jackpot;
import fr.emu129.domain.npc.Minigame;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;

/** La foire du Trool : une partie payée mène à l'arène, son résultat donne un lot, la roue garde ou vide sa cagnotte. */
class MinigamesTest {

    private static final int FAIR = 7411;
    private static final int ARENA = 7412;
    private static final int TICKET = 7220;
    private static final Minigame ARENA_GAME = new Minigame(12, Optional.of(new MapPosition(ARENA, 200)),
            Optional.of(new MapPosition(FAIR, 150)), List.of(new Minigame.Prize(1, TICKET, 3),
            new Minigame.Prize(2, TICKET, 1)));
    private static final Jackpot WHEEL = new Jackpot(900, 100, 20, 21, 1000, 50, 250);

    private final Map<Integer, Long> saved = new HashMap<>();
    private final JackpotRepository jackpots = new JackpotRepository() {
        @Override
        public OptionalLong find(int answerId) {
            return saved.containsKey(answerId) ? OptionalLong.of(saved.get(answerId)) : OptionalLong.empty();
        }

        @Override
        public void save(int answerId, long kamas) {
            saved.put(answerId, kamas);
        }
    };
    private final TestClock clock = new TestClock();
    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final InMemoryInventoryRepository inventoryRepository = new InMemoryInventoryRepository();
    private final Inventories inventories = new Inventories(inventoryRepository, characters, presence,
            new FixedExperience(), new Lives(characters, presence, clock));
    private final RecordingEventPublisher events = new RecordingEventPublisher();
    private final Minigames minigames = new Minigames(presence, new TeleportService(presence, maps, characters, events),
            new Gifts(new InMemoryItemTemplates().save(new ItemTemplate(TICKET, "Ticket", 89, ItemSuperType.RESOURCE,
                    1, 1, 1, List.of())), inventories, new SplittableRandom(1)), jackpots);
    private final PlayerCharacter player;
    private final PlayerCharacter absent;

    MinigamesTest() {
        maps.saveAll(List.of(map(FAIR), map(ARENA)));
        player = character("Joueur", 1);
        absent = character("Absent", 2);
        new EnterGameService(maps, inventories, presence, events, characters, new MapPosition(FAIR, 311))
                .enterGame(player, new RecordingConnection());
    }

    private static GameMap map(int id) {
        return new GameMap(id, "v", "", 15, 17, MapCoordinates.UNKNOWN, "HhGaeaaaaa".repeat(479));
    }

    private PlayerCharacter character(String name, long account) {
        return characters.add(new CharacterDraft(new AccountId(account), new CharacterName(name), Breed.IOP,
                Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(FAIR, 100)));
    }

    private int mapOfPlayer() {
        return presence.find(player.id()).orElseThrow().mapId();
    }

    private long kamas() {
        return characters.findById(player.id()).orElseThrow().kamas().amount();
    }

    private int tickets() {
        return inventoryRepository.load(player.id()).items().stream().mapToInt(Item::quantity).sum();
    }

    @Test
    void aGameTakesThePlayerToItsArenaAndBackWithThePrizeOfItsOutcome() {
        DialogStep started = minigames.start(player.id(), ARENA_GAME);

        assertThat(started).isInstanceOf(DialogStep.ScenarioRequested.class);
        DialogStep.ScenarioRequested scenario = (DialogStep.ScenarioRequested) started;
        assertThat(scenario.scenarioId()).isEqualTo(12);
        assertThat(scenario.arrival().orElseThrow().map().id()).isEqualTo(ARENA);
        assertThat(scenario.arrival().orElseThrow().cellId()).isEqualTo(200);
        assertThat(mapOfPlayer()).isEqualTo(ARENA);

        Optional<TeleportResult.Teleported> back = minigames.finish(player.id(), 1);

        assertThat(back.orElseThrow().map().id()).isEqualTo(FAIR);
        assertThat(back.orElseThrow().cellId()).isEqualTo(150);
        assertThat(mapOfPlayer()).isEqualTo(FAIR);
        assertThat(tickets()).isEqualTo(3);
        assertThat(minigames.finish(player.id(), 1)).as("a round pays once").isEmpty();
        assertThat(tickets()).isEqualTo(3);
    }

    @Test
    void anOutcomeWithoutPrizeGivesNothing() {
        minigames.start(player.id(), ARENA_GAME);

        assertThat(minigames.finish(player.id(), 0)).isPresent();

        assertThat(tickets()).isZero();
    }

    @Test
    void aResultAnnouncedWithoutAGameIsIgnored() {
        assertThat(minigames.finish(player.id(), 1)).isEmpty();
        assertThat(tickets()).isZero();
        assertThat(minigames.start(absent.id(), ARENA_GAME)).isEqualTo(new DialogStep.Ended());
        assertThat(minigames.finish(absent.id(), 1)).isEmpty();
    }

    @Test
    void aGameWithoutArenaIsPlayedOnTheSpot() {
        Minigame onTheSpot = new Minigame(13, Optional.empty(), Optional.empty(),
                List.of(new Minigame.Prize(1, TICKET, 2)));

        assertThat(minigames.start(player.id(), onTheSpot))
                .isEqualTo(new DialogStep.ScenarioRequested(13, Optional.empty()));
        assertThat(minigames.finish(player.id(), 1)).isEmpty();

        assertThat(mapOfPlayer()).isEqualTo(FAIR);
        assertThat(tickets()).isEqualTo(2);
    }

    @Test
    void leavingAGameBringsThePlayerOutOfTheArenaWithoutPrize() {
        minigames.start(player.id(), ARENA_GAME);

        minigames.leave(player.id());

        assertThat(mapOfPlayer()).isEqualTo(FAIR);
        assertThat(minigames.finish(player.id(), 1)).isEmpty();
        assertThat(tickets()).isZero();
        minigames.leave(player.id());
        assertThat(mapOfPlayer()).isEqualTo(FAIR);
    }

    @Test
    void aLostSpinFeedsTheJackpot() {
        assertThat(minigames.amountOf(WHEEL)).isEqualTo(1000);

        assertThat(minigames.spin(player.id(), WHEEL, false))
                .isEqualTo(new DialogStep.ScenarioRequested(20, Optional.empty()));
        assertThat(minigames.amountOf(WHEEL)).isEqualTo(1050);
        assertThat(minigames.finish(player.id(), 0)).isEmpty();

        assertThat(kamas()).isZero();
        assertThat(presence.find(player.id()).orElseThrow().cellId()).as("the wheel stops him on its last cell")
                .isEqualTo(250);
        minigames.spin(player.id(), WHEEL, false);
        assertThat(minigames.amountOf(WHEEL)).isEqualTo(1100);
    }

    @Test
    void aWonSpinEmptiesTheJackpotAndPaysWhenTheWheelStops() {
        minigames.spin(player.id(), WHEEL, false);

        assertThat(minigames.spin(player.id(), WHEEL, true))
                .isEqualTo(new DialogStep.ScenarioRequested(21, Optional.empty()));
        assertThat(minigames.amountOf(WHEEL)).as("back to its starting amount").isEqualTo(1000);
        assertThat(kamas()).as("not before the wheel stops").isZero();

        minigames.finish(player.id(), 0);

        assertThat(kamas()).isEqualTo(1050);
    }

    @Test
    void aJackpotWonIsPaidEvenIfThePlayerLeavesOrStartsAnotherGame() {
        minigames.spin(player.id(), WHEEL, true);
        minigames.leave(player.id());
        assertThat(kamas()).isEqualTo(1000);

        minigames.spin(player.id(), WHEEL, true);
        minigames.start(player.id(), ARENA_GAME);
        assertThat(kamas()).isEqualTo(2000);
    }
}
