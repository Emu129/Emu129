package fr.emu129.temporis.parchomancy;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Proxy;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Stat;
import fr.emu129.domain.character.Stats;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.monster.DropCondition;
import fr.emu129.domain.monster.MonsterLoot;
import fr.emu129.domain.scene.StepWatcher;
import fr.emu129.domain.scene.TouchWatcher;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.plugin.api.PluginMonsters;
import fr.emu129.plugin.api.PluginWorld;

class LeverRiddleTest {

    private static final CharacterId ANNA = new CharacterId(1);
    private static final int GLOVES = 8542;

    private final Climber anna = new Climber();
    private final Map<MapPosition, TouchWatcher> touchable = new HashMap<>();
    private final WallClock clock = new WallClock();
    private boolean knowsTheSpell;

    @BeforeEach
    void installTheRiddle() {
        PluginWorld world = (PluginWorld) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{PluginWorld.class}, (proxy, method, arguments) -> {
                    // Les quêtes et les sorties : voir ChallengeTowerTest.
                    if (method.getName().equals("watchTouch")) {
                        touchable.put((MapPosition) arguments[0], (TouchWatcher) arguments[1]);
                    }
                    return null;
                });
        LeverRiddle.read().install(world, anna, clock, 42, player -> knowsTheSpell);
    }

    @Test
    void onlyTheApprenticeGlovesMakeABouftouLeaveItsParchment() {
        List<MonsterLoot.Drop> drops = new ArrayList<>();
        PluginMonsters monsters = (PluginMonsters) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{PluginMonsters.class}, (proxy, method, arguments) -> {
                    drops.add((MonsterLoot.Drop) arguments[1]);
                    return null;
                });
        LeverRiddle.read().drop(monsters, anna);
        DropCondition.Deserved condition = (DropCondition.Deserved) drops.getFirst().condition();

        assertThat(condition.judge().test(ANNA)).isFalse();
        anna.worn.put(EquipmentSlot.WEAPON, GLOVES);
        assertThat(condition.judge().test(ANNA)).isTrue();
        anna.bag.put(LeverRiddle.PARCHMENT, 1);
        assertThat(condition.judge().test(ANNA)).as("one is enough").isFalse();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 6, 12})
    void theTombOpensThreeTimesADay(int hour) {
        anna.bag.put(LeverRiddle.PARCHMENT, 1);
        clock.time = LocalTime.of(hour + 1, 0);
        stepOnTheTomb();
        assertThat(anna.told).singleElement().asString().contains("pas l'heure");
        assertThat(anna.started).isEmpty();

        clock.time = LocalTime.of(hour, 59);
        stepOnTheTomb();
        assertThat(anna.bag).containsEntry(LeverRiddle.GRIMOIRE, 1).containsEntry(LeverRiddle.PARCHMENT, 0);
        assertThat(anna.started).containsExactly(LeverRiddle.QUEST);

        stepOnTheTomb();
        assertThat(anna.bag).as("it has only one").containsEntry(LeverRiddle.GRIMOIRE, 1);
        anna.bag.clear();
        stepOnTheTomb();
        assertThat(anna.bag).as("a lost one comes back").containsEntry(LeverRiddle.GRIMOIRE, 1);
    }

    @Test
    void theTombIgnoresWhoeverHasNoParchment() {
        stepOnTheTomb();

        assertThat(anna.told).isEmpty();
        assertThat(anna.bag).isEmpty();
    }

    @Test
    void theTenLeversWaitForTheirOutfitAndTheirTurn() {
        pull(2);
        assertThat(anna.told).containsExactly("Le levier ne bouge pas.");
        anna.startQuest(ANNA, LeverRiddle.QUEST);

        refuses(2);
        wear(8858, 8874, 8819, 8845);
        refuses(7);
        works(2);

        refuses(7);
        anna.worn.keySet().removeIf(slot -> slot != EquipmentSlot.BELT);
        anna.worn.put(EquipmentSlot.BELT, 1);
        works(7);

        wear(233, 2808, 8271, 8273, 8278, 8281);
        refuses(12);
        wear(233, 2808, 8271, 8273, 8278, 8281, 8285);
        works(12);

        wear(329, 233);
        refuses(14);
        wear(329);
        works(14);

        clock.time = LocalTime.of(9, 19);
        refuses(21);
        clock.time = LocalTime.of(9, 20);
        works(21);

        wear(620);
        works(27);

        refuses(32);
        anna.stats = Stats.of(Map.of(Stat.ACTION_POINTS, 7, Stat.MOVEMENT_POINTS, 5));
        works(32);

        wear(1695, 6494, 6998, 7003);
        works(35);
        works(38);
        wear(8533, 8534, 8535, 8536, 8537, 8538);
        works(42);
        assertThat(anna.told.getLast()).contains("trappe");
    }

    @Test
    void theOtherLeversDoNothing() {
        anna.startQuest(ANNA, LeverRiddle.QUEST);

        refuses(1);
        assertThat(touchable.keySet()).filteredOn(object -> object.cellId() == LeverRiddle.LEVER).hasSize(42);
    }

    @Test
    void theTrapdoorOpensOnceEveryRiddleIsSolved() {
        StepWatcher hall = LeverRiddle.trapdoor(anna, (player, cells) -> Optional.empty());

        assertThat(hall.walked(ANNA, List.of(122, 108))).isEmpty();
        anna.finished = Set.of(LeverRiddle.QUEST);
        assertThat(hall.walked(ANNA, List.of(108, 122))).as("only passing by").isEmpty();
        assertThat(hall.walked(ANNA, List.of(122, 108))).map(MapPosition::mapId)
                .contains(LeverRiddle.SECRET_ROOM.mapId());
    }

    @Test
    void thePedestalGivesThePageOfTheHiddenSpellOnce() {
        TouchWatcher pedestal = touchable.get(LeverRiddle.PEDESTAL);

        pedestal.touched(ANNA);
        pedestal.touched(ANNA);
        assertThat(anna.bag).containsExactly(Map.entry(SpellScrolls.HIDDEN_SCROLL, 1));

        anna.bag.clear();
        knowsTheSpell = true;
        pedestal.touched(ANNA);
        assertThat(anna.bag).isEmpty();
    }

    private void stepOnTheTomb() {
        touchable.get(LeverRiddle.TOMB.getFirst()).touched(ANNA);
    }

    private void wear(int... items) {
        anna.worn.clear();
        for (int slot = 0; slot < items.length; slot++) {
            anna.worn.put(EquipmentSlot.values()[slot], items[slot]);
        }
    }

    private void refuses(int floor) {
        int before = anna.completed.size();
        pull(floor);
        assertThat(anna.completed).as("lever of floor " + floor).hasSize(before);
    }

    private void works(int floor) {
        int before = anna.completed.size();
        pull(floor);
        assertThat(anna.completed).as("lever of floor " + floor).hasSize(before + 1);
    }

    private void pull(int floor) {
        touchable.get(new MapPosition(20500 + floor, LeverRiddle.LEVER)).touched(ANNA);
    }

    /** Une horloge qu'on règle à la main. */
    private static final class WallClock extends Clock {

        private LocalTime time = LocalTime.NOON;

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Instant instant() {
            return LocalDate.EPOCH.atTime(time).toInstant(ZoneOffset.UTC);
        }
    }
}
