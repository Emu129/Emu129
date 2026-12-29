package fr.emu129.application.service.event;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.MonthDay;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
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
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.calendar.EggHunt;
import fr.emu129.domain.calendar.EventSchedule;
import fr.emu129.domain.calendar.EventSeason;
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
import fr.emu129.domain.scene.MapPopulator;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;

/** Les Krokilles semées pendant l'événement, et les deux dragons qu'elles éveillent en disparaissant. */
class EggHuntsTest {

    private static final int DRAGOEUF = 853;
    private static final int EGG = 2795;
    private static final int GROZILLA = 2800;
    private static final int GRASMERA = 2801;
    private static final int LAIR = 4;
    private static final List<Integer> BEACH = List.of(1, 2, 3);
    private static final List<Integer> CAVE = List.of(5);
    private static final Map<Integer, Integer> EGG_AND_GUARD = Map.of(EGG, 1, DRAGOEUF, 2);
    private static final Map<Integer, Integer> DRAGONS = Map.of(GROZILLA, 1, GRASMERA, 1);

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryMonsterRepository monsters = new InMemoryMonsterRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final ManualFightScheduler scheduler = new ManualFightScheduler();
    private final MapPopulations populations = new MapPopulations(new InMemoryNpcRepository(), monsters,
            new InMemoryTeleporters(), new MapPopulator(new SplittableRandom(1)));
    private final WorldEvents events = new WorldEvents(Map.of(WorldEvent.GROZILLA, new EventSchedule(
            EventSchedule.Mode.OFF, new EventSeason(MonthDay.of(8, 1), MonthDay.of(8, 31)))), new TestClock(),
            scheduler);
    private final RecordingConnection hunter = new RecordingConnection();
    private final EggHunts hunts;

    EggHuntsTest() {
        List<Integer> places = Stream.of(BEACH, CAVE, List.of(LAIR)).flatMap(List::stream).toList();
        maps.saveAll(places.stream().map(id -> new GameMap(id, "v", "", 15, 17, new MapCoordinates(id, 7, 23),
                "HhGaeaaaaa".repeat(479))).toList());
        monsters.saveMonsters(List.of(monster(DRAGOEUF, "Dragoeuf"), monster(EGG, "Krokille"),
                monster(GROZILLA, "Grozilla"), monster(GRASMERA, "Grasmera")));
        monsters.saveRules(places.stream().map(map ->
                new MapMonsterRules(map, List.of(new MonsterGrade(DRAGOEUF, 5)), 1, 4)).toList());
        hunts = new EggHunts(events, new InMemoryEvents().hide(WorldEvent.GROZILLA, new EggHunt(EGG,
                List.of(new EggHunt.Clutch(BEACH, 2), new EggHunt.Clutch(CAVE, 3)), List.of(GROZILLA, GRASMERA),
                List.of(LAIR))), populations, maps, presence, scheduler, new SplittableRandom(2));
        events.onChange(hunts::changed);
        hunts.release();
        standOn(LAIR);
    }

    private static MonsterTemplate monster(int id, String name) {
        return new MonsterTemplate(id, name, 1, MonsterTemplate.DEFAULT_COLORS, List.of(5));
    }

    private CharacterId standOn(int map) {
        CharacterId id = new CharacterId(9);
        presence.place(new OnlinePlayer(new CharacterDraft(new AccountId(1), new CharacterName("Chasseur"), Breed.IOP,
                Gender.MALE, new Level(200), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(map, 100)).withId(id), Orientation.DEFAULT, hunter));
        return id;
    }

    private List<MonsterGroup> groupsLedBy(int monster, int map) {
        return populations.of(maps.findById(map).orElseThrow()).monsterGroups().stream()
                .filter(group -> group.members().getFirst().monster().id() == monster).toList();
    }

    private List<Integer> eggs() {
        List<Integer> places = new ArrayList<>(BEACH);
        places.addAll(CAVE);
        return places.stream().filter(map -> !groupsLedBy(EGG, map).isEmpty()).toList();
    }

    private void defeat(int leader, int map, Map<Integer, Integer> species) {
        populations.takeGroup(map, groupsLedBy(leader, map).getFirst().actorId());
        CharacterId winner = standOn(map);
        hunts.defeated(winner, species);
        hunts.defeated(winner, species);
    }

    private void run(EventSchedule.Mode mode) {
        events.choose(WorldEvent.GROZILLA, mode);
    }

    @Test
    void theEggsOnlyAppearDuringTheEvent() {
        assertThat(eggs()).isEmpty();
        assertThat(hunts.progress()).isEmpty();

        run(EventSchedule.Mode.ON);
        assertThat(eggs()).as("two on the beach, and no more than one a map in the cave").hasSize(3).contains(5);
        assertThat(hunts.progress()).containsExactly("Grozilla et Grasmera : œufs sur les cartes " + eggs());
        run(EventSchedule.Mode.ON);
        assertThat(eggs()).hasSize(3);

        run(EventSchedule.Mode.OFF);
        assertThat(eggs()).isEmpty();
        assertThat(hunts.progress()).isEmpty();
        assertThat(scheduler.delays()).isEmpty();
    }

    @Test
    void theLastEggWakesTheDragonsAndTheyLeaveNewEggsBehind() {
        run(EventSchedule.Mode.ON);
        List<Integer> places = eggs();
        defeat(EGG, places.get(0), EGG_AND_GUARD);
        defeat(EGG, places.get(1), EGG_AND_GUARD);
        assertThat(groupsLedBy(GROZILLA, LAIR)).isEmpty();

        hunts.defeated(standOn(LAIR), EGG_AND_GUARD);
        assertThat(groupsLedBy(GROZILLA, LAIR)).as("this one was summoned, not laid").isEmpty();

        defeat(EGG, places.get(2), EGG_AND_GUARD);
        assertThat(groupsLedBy(GROZILLA, LAIR)).singleElement().satisfies(group -> assertThat(group.members())
                .extracting(member -> member.monster().id()).containsExactly(GROZILLA, GRASMERA));
        assertThat(hunter.received()).filteredOn(ChatNotification.Announcement.class::isInstance).containsExactly(
                new ChatNotification.Announcement("La dernière Krokille est détruite : Grozilla et Grasmera "
                        + "s'éveillent en [4,7] !"));
        assertThat(hunts.progress()).containsExactly("Grozilla et Grasmera : éveil sur la carte " + LAIR);

        hunts.defeated(standOn(1), DRAGONS);
        assertThat(scheduler.delays()).as("not these dragons").isEmpty();
        defeat(GROZILLA, LAIR, DRAGONS);
        assertThat(scheduler.delays()).containsExactly(EggHunts.NEW_EGGS_AFTER);
        assertThat(eggs()).isEmpty();
        scheduler.runNext();
        assertThat(eggs()).hasSize(3);
    }

    @Test
    void whatIsBeingFoughtWhenTheEventEndsIsRemovedLater() {
        run(EventSchedule.Mode.ON);
        int fought = eggs().getFirst();
        MonsterGroup group = populations.takeGroup(fought, groupsLedBy(EGG, fought).getFirst().actorId()).orElseThrow();
        standOn(fought);

        run(EventSchedule.Mode.OFF);
        assertThat(scheduler.delays()).containsExactly(EggHunts.RETRY_TIME);
        populations.returnGroup(maps.findById(fought).orElseThrow(), group);
        scheduler.runNext();
        assertThat(eggs()).isEmpty();
        assertThat(hunts.progress()).isEmpty();
        assertThat(hunter.received()).anyMatch(MapNotification.InhabitantRemoved.class::isInstance);
    }

    @Test
    void theDragonsDoNotWakeOnceTheEventIsOver() {
        run(EventSchedule.Mode.ON);
        for (int place : eggs().subList(0, 2)) {
            defeat(EGG, place, EGG_AND_GUARD);
        }
        int last = eggs().getFirst();
        populations.takeGroup(last, groupsLedBy(EGG, last).getFirst().actorId());
        run(EventSchedule.Mode.OFF);

        hunts.defeated(standOn(last), EGG_AND_GUARD);
        assertThat(groupsLedBy(GROZILLA, LAIR)).isEmpty();
        hunts.defeated(new CharacterId(77), EGG_AND_GUARD);
    }
}
