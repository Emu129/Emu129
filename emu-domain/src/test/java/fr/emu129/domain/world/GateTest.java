package fr.emu129.domain.world;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.character.MapPosition;

class GateTest {

    private static final Duration OPENING = Duration.ofSeconds(30);
    private static final Set<MapPosition> DOORS = Set.of(new MapPosition(1, 100));
    private static final Set<MapPosition> LEVER = Set.of(new MapPosition(1, 200));
    private static final Gate.Condition SLAB = new Gate.Condition(Gate.Occupant.PLAYER, Set.of(new MapPosition(2, 300)),
            OptionalInt.empty());

    private static Gate gate(int id, Set<MapPosition> levers, List<Gate.Condition> conditions, Optional<String> maze) {
        return new Gate(id, DOORS, DOORS, levers, conditions, OPENING, maze);
    }

    @Test
    void aGateStaysOpenForAWhile() {
        assertThatThrownBy(() -> new Gate(1, DOORS, DOORS, LEVER, List.of(), Duration.ZERO, Optional.empty()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Gate(1, DOORS, DOORS, LEVER, List.of(), Duration.ofSeconds(-1), Optional.empty()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(new Gate(1, DOORS, DOORS, LEVER, List.of(), Duration.ofMillis(1), Optional.empty()).opening())
                .isEqualTo(Duration.ofMillis(1));
    }

    @Test
    void somethingMustOpenAGate() {
        assertThatThrownBy(() -> gate(1, Set.of(), List.of(), Optional.empty()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(gate(1, LEVER, List.of(), Optional.empty()).levers()).isEqualTo(LEVER);
        assertThat(gate(1, Set.of(), List.of(SLAB), Optional.empty()).conditions()).containsExactly(SLAB);
    }

    @Test
    void aGateWithoutLeverOpensWhenSomeoneStandsOnItsSlabs() {
        Gate gate = gate(1, Set.of(), List.of(SLAB), Optional.empty());

        assertThat(gate.opensBySteppingOn(2)).isTrue();
        assertThat(gate.opensBySteppingOn(1)).isFalse();
    }

    @Test
    void aGateWithALeverWaitsForIt() {
        assertThat(gate(1, LEVER, List.of(SLAB), Optional.empty()).opensBySteppingOn(2)).isFalse();
    }

    @Test
    void gatesOfTheSameMazeExcludeEachOther() {
        Gate north = gate(1, LEVER, List.of(), Optional.of("minotoror"));
        Gate south = gate(2, LEVER, List.of(), Optional.of("minotoror"));
        Gate elsewhere = gate(3, LEVER, List.of(), Optional.of("other"));
        Gate ordinary = gate(4, LEVER, List.of(), Optional.empty());
        Gate alsoOrdinary = gate(5, LEVER, List.of(), Optional.empty());

        assertThat(north.excludes(south)).isTrue();
        assertThat(north.excludes(north)).isFalse();
        assertThat(north.excludes(elsewhere)).isFalse();
        assertThat(north.excludes(ordinary)).isFalse();
        assertThat(ordinary.excludes(alsoOrdinary)).isFalse();
    }

    @Test
    void onlyAnItemSlabExpectsAnItem() {
        Set<MapPosition> cells = Set.of(new MapPosition(2, 300));

        assertThat(new Gate.Condition(Gate.Occupant.ITEM, cells, OptionalInt.of(311)).itemTemplateId()).hasValue(311);
        assertThat(new Gate.Condition(Gate.Occupant.MONSTERS, cells, OptionalInt.empty()).occupant())
                .isEqualTo(Gate.Occupant.MONSTERS);
        assertThatThrownBy(() -> new Gate.Condition(Gate.Occupant.ITEM, cells, OptionalInt.empty()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Gate.Condition(Gate.Occupant.PLAYER, cells, OptionalInt.of(311)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Gate.Condition(Gate.Occupant.PLAYER, Set.of(), OptionalInt.empty()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
