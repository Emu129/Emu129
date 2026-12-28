package fr.emu129.domain.item;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;
import java.util.Random;
import java.util.function.IntFunction;
import java.util.random.RandomGenerator;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import fr.emu129.domain.character.Characteristic;

class UseActionTest {

    /** Rend toujours la même valeur, sans dépasser la borne demandée. */
    private static RandomGenerator always(int value) {
        return new Random() {
            @Override
            public int nextInt(int bound) {
                return Math.min(value, bound - 1);
            }

            @Override
            public int nextInt(int origin, int bound) {
                return Math.clamp(value, origin, bound - 1);
            }
        };
    }

    static Stream<IntFunction<UseAction>> positiveOnly() {
        return Stream.of(UseAction.ChangeLook::new, UseAction.LearnSpell::new, UseAction.LearnEmote::new,
                UseAction.ForgetSpellLevel::new, UseAction.ForgetJob::new, UseAction.EnhancePet::new,
                UseAction.LearnJob::new, UseAction.Revive::new, UseAction.HealAllies::new,
                UseAction.ReviveAllies::new, UseAction.GoToVillage::new,
                value -> new UseAction.GainJobExperience(value, 1), value -> new UseAction.GainJobExperience(1, value),
                value -> new UseAction.HatchMonster(value, 1), value -> new UseAction.HatchMonster(1, value),
                value -> new UseAction.MarkTarget(value, 1), value -> new UseAction.MarkTarget(1, value),
                value -> new UseAction.GiveItem(value, 1), value -> new UseAction.GiveItem(1, value),
                value -> new UseAction.LaunchFirework(value, 1), value -> new UseAction.LaunchFirework(1, value));
    }

    @ParameterizedTest
    @MethodSource("positiveOnly")
    void anIdentifierOrAnAmountStartsAtOne(IntFunction<UseAction> action) {
        assertThatCode(() -> action.apply(1)).doesNotThrowAnyException();
        assertThatThrownBy(() -> action.apply(0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> action.apply(-1)).isInstanceOf(IllegalArgumentException.class);
    }

    static Stream<Ranges> ranges() {
        return Stream.of(UseAction.RestoreLife::new, UseAction.RestoreEnergy::new, UseAction.GainExperience::new,
                (min, max) -> new UseAction.GainCharacteristic(Characteristic.STRENGTH, min, max),
                UseAction.GainCharacteristicPoints::new, UseAction.GainSpellPoints::new, UseAction.GainKamas::new);
    }

    @FunctionalInterface
    interface Ranges {
        UseAction.Ranged of(int min, int max);
    }

    @ParameterizedTest
    @MethodSource("ranges")
    void aRangeGoesFromZeroUpwardsAndItsBoundsAreInOrder(Ranges ranges) {
        assertThat(ranges.of(0, 0).max()).isZero();
        assertThat(ranges.of(3, 3).min()).isEqualTo(3);
        assertThatThrownBy(() -> ranges.of(-1, 5)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ranges.of(6, 5)).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @MethodSource("ranges")
    void aRangeIsRolledBetweenItsBoundsBothIncluded(Ranges ranges) {
        UseAction.Ranged range = ranges.of(10, 20);

        assertThat(range.roll(always(0))).isEqualTo(10);
        assertThat(range.roll(always(15))).isEqualTo(15);
        assertThat(range.roll(always(1000))).isEqualTo(20);
    }

    @Test
    void aFixedValueNeedsNoRoll() {
        RandomGenerator never = new Random() {
            @Override
            public int nextInt(int origin, int bound) {
                throw new AssertionError("No roll expected");
            }
        };

        assertThat(new UseAction.RestoreLife(12, 12).roll(never)).isEqualTo(12);
    }

    @Test
    void aTeleportGoesToAKnownMapAndCell() {
        assertThat(new UseAction.Teleport(0, 0).mapId()).isZero();
        assertThatThrownBy(() -> new UseAction.Teleport(-1, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new UseAction.Teleport(0, -1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aSurpriseNeedsAtLeastOneGiftAndOnlyPositiveChances() {
        assertThatThrownBy(() -> new UseAction.GiveOneOf(Map.of())).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new UseAction.GiveOneOf(Map.of(1, 0))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new UseAction.GiveOneOf(Map.of(1, 5, 2, -1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(new UseAction.GiveOneOf(Map.of(1, 1)).draw(always(0))).isEqualTo(1);
    }

    @Test
    void aSurpriseGivesEachGiftInProportionToItsChances() {
        UseAction.GiveOneOf surprise = new UseAction.GiveOneOf(Map.of(100, 2, 200, 3, 300, 1));

        // Six tirages possibles, dans l'ordre des modèles : 100, 100, 200, 200, 200, 300.
        assertThat(Stream.of(0, 1, 2, 3, 4, 5).map(roll -> surprise.draw(always(roll))))
                .containsExactly(100, 100, 200, 200, 200, 300);
    }

    @Test
    void aSurpriseDrawsAmongTheSumOfItsChances() {
        UseAction.GiveOneOf surprise = new UseAction.GiveOneOf(Map.of(100, 2, 200, 3));
        int[] bound = new int[1];
        RandomGenerator recording = new Random() {
            @Override
            public int nextInt(int limit) {
                bound[0] = limit;
                return 0;
            }
        };

        surprise.draw(recording);

        assertThat(bound[0]).isEqualTo(5);
    }
}
