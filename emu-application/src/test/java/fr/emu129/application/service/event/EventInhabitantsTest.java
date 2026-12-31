package fr.emu129.application.service.event;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.MonthDay;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.InMemoryEvents;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryMonsterRepository;
import fr.emu129.application.fake.InMemoryNpcRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemoryTeleporters;
import fr.emu129.application.fake.ManualFightScheduler;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.admin.EventCommands;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.calendar.EventSchedule;
import fr.emu129.domain.calendar.EventSeason;
import fr.emu129.domain.calendar.MonsterReplacement;
import fr.emu129.domain.calendar.WorldEvent;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.monster.MapMonsterRules;
import fr.emu129.domain.monster.MonsterGrade;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.npc.NpcTemplate;
import fr.emu129.domain.scene.MapPopulator;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;

/** Les monstres d'un événement : ceux qui en remplacent d'autres, et celui qui se promène. */
class EventInhabitantsTest {

    private static final int GOBBALL = 101;
    private static final int CURSED_GOBBALL = 793;
    private static final int VALENTINE_GOBBALL = 1232;
    private static final int JACK = 3019;
    private static final int VISITOR = 1232;
    private static final int HAUNTED = 1;
    private static final int ELSEWHERE = 2;
    private static final int HAUNTED_AREA = 5;
    private static final CharacterId WINNER = new CharacterId(1);

    private final TestClock clock = new TestClock();
    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryNpcRepository npcs = new InMemoryNpcRepository();
    private final InMemoryMonsterRepository monsters = new InMemoryMonsterRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final ManualFightScheduler scheduler = new ManualFightScheduler();
    private final MapPopulations populations = new MapPopulations(npcs, monsters,
            new InMemoryTeleporters(), new MapPopulator(new SplittableRandom(1)), clock);
    private final WorldEvents events = new WorldEvents(Map.of(
            WorldEvent.HALLOWEEN, new EventSchedule(EventSchedule.Mode.OFF,
                    new EventSeason(MonthDay.of(10, 20), MonthDay.of(11, 3))),
            WorldEvent.VALENTINE, new EventSchedule(EventSchedule.Mode.OFF,
                    new EventSeason(MonthDay.of(2, 14), MonthDay.of(2, 21)))), clock,
            scheduler);
    private final InMemoryEvents repository = new InMemoryEvents()
            .replace(WorldEvent.HALLOWEEN, new MonsterReplacement(HAUNTED_AREA, GOBBALL, CURSED_GOBBALL))
            .replace(WorldEvent.VALENTINE, new MonsterReplacement(HAUNTED_AREA, GOBBALL, VALENTINE_GOBBALL))
            .wander(WorldEvent.HALLOWEEN, JACK, List.of(HAUNTED))
            .welcome(WorldEvent.HALLOWEEN, new NpcSpawn(VISITOR, new MapPosition(HAUNTED, 200), Orientation.DEFAULT));
    private final EventWanderers wanderers;
    private final EggHunts hunts;
    private final RecordingConnection witness = new RecordingConnection();

    EventInhabitantsTest() {
        maps.saveAll(List.of(map(HAUNTED, HAUNTED_AREA), map(ELSEWHERE, 6)));
        monsters.saveMonsters(Stream.of(GOBBALL, CURSED_GOBBALL, VALENTINE_GOBBALL, JACK)
                .map(id -> new MonsterTemplate(id, "M" + id, 1,
                MonsterTemplate.DEFAULT_COLORS, List.of(5))).toList());
        monsters.saveRules(Stream.of(HAUNTED, ELSEWHERE)
                .map(map -> new MapMonsterRules(map, List.of(new MonsterGrade(GOBBALL, 5)), 2, 4)).toList());
        EventMonsters residents = new EventMonsters(events, repository, populations, maps, presence);
        populations.replaceMonstersWith(residents::monsterOn);
        events.onChange(residents::changed);
        npcs.saveTemplates(List.of(new NpcTemplate(VISITOR, "Félix Nowel", 30, 100, 100, 0, NpcTemplate.DEFAULT_COLOR,
                NpcTemplate.DEFAULT_COLOR, NpcTemplate.DEFAULT_COLOR, "0,0,0,0,0", NpcTemplate.NO_EXTRA_CLIP, 0,
                NpcTemplate.NO_DIALOG)));
        EventNpcs visitors = new EventNpcs(events, repository, populations, maps, presence);
        populations.welcomeNpcsWith(visitors::on);
        events.onChange(visitors::changed);
        wanderers = new EventWanderers(events, repository, populations, maps, presence, scheduler,
                new SplittableRandom(2));
        events.onChange(wanderers::changed);
        hunts = new EggHunts(events, repository, populations, maps, presence, scheduler, new SplittableRandom(3));
        wanderers.release();
        presence.place(new OnlinePlayer(new CharacterDraft(new AccountId(1), new CharacterName("Temoin"), Breed.IOP,
                Gender.MALE, new Level(30), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(HAUNTED, 100)).withId(new CharacterId(9)), Orientation.DEFAULT, witness));
    }

    private static GameMap map(int id, int subArea) {
        return new GameMap(id, "v", "", 15, 17, new MapCoordinates(id, 0, subArea), "HhGaeaaaaa".repeat(479));
    }

    private List<Integer> speciesOn(int mapId) {
        return populations.of(maps.findById(mapId).orElseThrow()).monsterGroups().stream()
                .flatMap(group -> group.members().stream()).map(member -> member.monster().id()).distinct().sorted()
                .toList();
    }

    private void run(EventSchedule.Mode mode) {
        events.choose(WorldEvent.HALLOWEEN, mode);
    }

    private MonsterGroup jackGroup() {
        return populations.ifPopulated(HAUNTED).orElseThrow().monsterGroups().stream()
                .filter(group -> group.members().getFirst().monster().id() == JACK).findFirst().orElseThrow();
    }

    @Test
    void theHabitantsOfAnAreaGiveWayWhileTheEventLasts() {
        assertThat(speciesOn(HAUNTED)).containsExactly(GOBBALL);
        assertThat(speciesOn(ELSEWHERE)).containsExactly(GOBBALL);

        run(EventSchedule.Mode.ON);
        assertThat(speciesOn(HAUNTED)).containsExactly(CURSED_GOBBALL, JACK);
        assertThat(speciesOn(ELSEWHERE)).containsExactly(GOBBALL);
        assertThat(witness.received()).anyMatch(MapNotification.InhabitantRemoved.class::isInstance)
                .anyMatch(MapNotification.InhabitantsAppeared.class::isInstance);

        run(EventSchedule.Mode.OFF);
        assertThat(speciesOn(HAUNTED)).containsExactly(GOBBALL);
    }

    @Test
    void aVisitorOnlyStaysWhileTheEventLasts() {
        assertThat(visitorsOn(HAUNTED)).isEmpty();

        run(EventSchedule.Mode.ON);
        assertThat(visitorsOn(HAUNTED)).containsExactly(VISITOR);
        assertThat(visitorsOn(ELSEWHERE)).isEmpty();

        run(EventSchedule.Mode.OFF);
        assertThat(visitorsOn(HAUNTED)).isEmpty();
    }

    private List<Integer> visitorsOn(int mapId) {
        return populations.of(maps.findById(mapId).orElseThrow()).npcs().stream().map(npc -> npc.template().id())
                .toList();
    }

    @Test
    void aWandererLeavesWithItsEventAndComesBackWithTheNext() {
        run(EventSchedule.Mode.ON);
        run(EventSchedule.Mode.OFF);
        assertThat(wanderers.places()).isEmpty();
        assertThat(speciesOn(HAUNTED)).containsExactly(GOBBALL);
        assertThat(scheduler.delays()).as("nobody left to look for").isEmpty();

        run(EventSchedule.Mode.ON);
        assertThat(speciesOn(HAUNTED)).containsExactly(CURSED_GOBBALL, JACK);
    }

    @Test
    void anotherEventDoesNotDriveAWandererAway() {
        run(EventSchedule.Mode.ON);
        int groups = populations.ifPopulated(HAUNTED).orElseThrow().monsterGroups().size();

        events.launch(WorldEvent.VALENTINE, Duration.ofHours(1));
        assertThat(speciesOn(HAUNTED)).contains(JACK);
        assertThat(populations.ifPopulated(HAUNTED).orElseThrow().monsterGroups()).hasSize(groups)
                .extracting(MonsterGroup::actorId).doesNotHaveDuplicates();
    }

    @Test
    void ofTwoEventsThatClaimTheSameMonsterHalloweenAlwaysWins() {
        events.launch(WorldEvent.VALENTINE, Duration.ofHours(2));
        assertThat(speciesOn(HAUNTED)).containsExactly(VALENTINE_GOBBALL);

        events.launch(WorldEvent.HALLOWEEN, Duration.ofHours(1));
        assertThat(speciesOn(HAUNTED)).containsExactly(CURSED_GOBBALL, JACK);

        clock.advance(Duration.ofHours(1));
        scheduler.runLatest();
        assertThat(speciesOn(HAUNTED)).containsExactly(VALENTINE_GOBBALL);

        clock.advance(Duration.ofHours(1));
        scheduler.runLatest();
        assertThat(speciesOn(HAUNTED)).as("nothing is left").containsExactly(GOBBALL);
        assertThat(wanderers.places()).isEmpty();
    }

    @Test
    void aGroupBeatenByNoOneDoesNotOutliveItsEvent() {
        run(EventSchedule.Mode.ON);
        GameMap map = maps.findById(HAUNTED).orElseThrow();
        MonsterGroup cursed = populations.of(map).monsterGroups().stream().filter(group -> !group.temporary())
                .findFirst().orElseThrow();
        populations.takeGroup(HAUNTED, cursed.actorId());
        assertThat(populations.returnFromFight(map, cursed)).as("the event goes on").isPresent();

        populations.takeGroup(HAUNTED, cursed.actorId());
        clock.advance(Duration.ofSeconds(1));
        run(EventSchedule.Mode.OFF);
        assertThat(populations.returnFromFight(map, cursed)).isEmpty();
        assertThat(speciesOn(HAUNTED)).containsExactly(GOBBALL);
    }

    @Test
    void aDefeatedWandererComesBackLater() {
        run(EventSchedule.Mode.ON);
        assertThat(wanderers.places()).containsExactly(Map.entry(JACK, HAUNTED));
        wanderers.defeated(WINNER, Map.of(JACK, 1));
        assertThat(scheduler.delays()).as("still on its map").isEmpty();

        populations.takeGroup(HAUNTED, jackGroup().actorId());
        wanderers.defeated(WINNER, Map.of(JACK, 1, GOBBALL, 2));
        wanderers.defeated(new CharacterId(2), Map.of(JACK, 1));
        assertThat(scheduler.delays()).as("once for the whole team").containsExactly(EventWanderers.RETURN_TIME);
        assertThat(speciesOn(HAUNTED)).doesNotContain(JACK);

        scheduler.runNext();
        assertThat(speciesOn(HAUNTED)).contains(JACK);
    }

    @Test
    void aWandererDoesNotComeBackAfterTheEvent() {
        run(EventSchedule.Mode.ON);
        populations.takeGroup(HAUNTED, jackGroup().actorId());
        wanderers.defeated(WINNER, Map.of(JACK, 1));
        run(EventSchedule.Mode.OFF);

        scheduler.runNext();
        assertThat(speciesOn(HAUNTED)).containsExactly(GOBBALL);
        assertThat(wanderers.places()).isEmpty();
    }

    @Test
    void gameMastersSeeAndSwitchTheEvents() {
        EventCommands commands = new EventCommands(events, wanderers, hunts);

        assertThat(answer(commands, "LIST")).startsWith("2. Halouine (HALLOWEEN) : arrêté, coupé à la main ou par les réglages.");
        assertThat(answer(commands, "halouine", "on")).isEqualTo(
                "2. Halouine (HALLOWEEN) : en cours, lancé à la main ou par les réglages.\nMonstre 3019 : carte 1");
        assertThat(answer(commands, "HALLOWEEN", "AUTO")).contains("du 20/10 au 03/11");
        assertThat(answer(commands, "CARNAVAL", "ON")).startsWith("Événement inconnu : CARNAVAL");
        assertThat(answer(commands)).startsWith("Usage : ");
        assertThat(answer(commands, "HALLOWEEN", "PEUT-ETRE")).startsWith("Usage : ");
    }

    @Test
    void aGameMasterRunsAnEventForAWhile() {
        EventCommands commands = new EventCommands(events, wanderers, hunts);

        assertThat(answer(commands, "2", "3723")).isEqualTo("2. Halouine (HALLOWEEN) : en cours, lancé pour encore "
                + "1 h 2 min 3 s, sinon coupé à la main ou par les réglages.\nMonstre 3019 : carte 1");
        assertThat(speciesOn(HAUNTED)).containsExactly(CURSED_GOBBALL, JACK);
        assertThat(visitorsOn(HAUNTED)).containsExactly(VISITOR);

        clock.advance(Duration.ofSeconds(3600));
        assertThat(answer(commands, "LIST")).contains("encore 2 min 3 s, ");
        assertThat(answer(commands, "Halouine", "60")).as("a new length replaces the old one").contains("encore 1 min, ");

        clock.advance(Duration.ofSeconds(60));
        scheduler.runLatest();
        assertThat(speciesOn(HAUNTED)).containsExactly(GOBBALL);
        assertThat(visitorsOn(HAUNTED)).isEmpty();
        assertThat(wanderers.places()).isEmpty();
        assertThat(answer(commands, "LIST")).doesNotContain("lancé pour");
    }

    @Test
    void aWrongNumberOrLengthChangesNothing() {
        EventCommands commands = new EventCommands(events, wanderers, hunts);

        assertThat(answer(commands, "9", "3600")).startsWith("Événement inconnu : 9.");
        for (String length : List.of("0", "-5", "2592001", "99999999999999999999")) {
            assertThat(answer(commands, "2", length)).startsWith("Durée invalide : " + length + ".");
        }
        assertThat(answer(commands, "2", "1h")).startsWith("Usage : ");
        assertThat(events.isRunning(WorldEvent.HALLOWEEN)).isFalse();
        assertThat(scheduler.delays()).isEmpty();
    }

    private String answer(EventCommands commands, String... arguments) {
        ConsoleReply reply = commands.commands().getFirst().action()
                .run(presence.find(new CharacterId(9)).orElseThrow(), List.of(arguments));
        return reply.lines().stream().map(ConsoleReply.ConsoleLine::text).collect(Collectors.joining("\n"));
    }
}
