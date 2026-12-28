package fr.emu129.domain.job;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.random.RandomGenerator;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;

/** Les chances d'une rune au point près, et les tirages qui séparent succès critique, succès neutre et échec. */
class ForgemagicChanceTest {

    private static final int STRENGTH = 118;
    private static final int WISDOM = 124;
    private static final int VITALITY = 125;
    private static final int REMOVE_STRENGTH = 157;
    private static final ForgeRune FO = new ForgeRune(1519, STRENGTH, 1, 1);
    private static final ForgeRune VI = new ForgeRune(1523, VITALITY, 3, 1);
    private static final ForgeRune SA = new ForgeRune(1521, WISDOM, 1, 6);
    private static final ItemTemplate HAT = new ItemTemplate(8243, "Coiffe", 16, ItemSuperType.HAT, 10, 5, 100,
            List.of(new ItemEffect(VITALITY, 10, 20), new ItemEffect(STRENGTH, 5, 10)));

    /** Un serveur dix fois plus généreux, pour que les chances ne s'écrasent pas toutes sur 1 %. */
    private final Forgemagic generous = new Forgemagic(List.of(FO, VI, SA), 10);

    private static RandomGenerator rolling(int value) {
        return new RandomGenerator() {
            @Override
            public long nextLong() {
                return 0;
            }

            @Override
            public int nextInt(int bound) {
                return Math.min(value, bound - 1);
            }
        };
    }

    private static List<ItemEffect> hat(int vitality, int strength) {
        return List.of(ItemEffect.fixed(VITALITY, vitality), ItemEffect.fixed(STRENGTH, strength));
    }

    @Test
    void theRateOfTheServerMustBePositive() {
        assertThatThrownBy(() -> new Forgemagic(List.of(FO), 0)).isInstanceOf(IllegalArgumentException.class);
        assertThat(new Forgemagic(List.of(FO), 0.01).chance(HAT, hat(15, 5), FO)).as("never under 1 %").isEqualTo(1);
        assertThat(new Forgemagic(List.of(FO, VI), 1000).chance(HAT, hat(15, 5), FO)).as("never above 100 %")
                .isEqualTo(100);
    }

    @Test
    void theSmallestRuneOfAnEffectGivesTheWeightOfOnePoint() {
        ForgeRune heavy = new ForgeRune(1, STRENGTH, 1, 5);
        ForgeRune bigWisdom = new ForgeRune(2, WISDOM, 10, 30);

        assertThat(new Forgemagic(List.of(FO, heavy), 1).unitWeight(STRENGTH)).as("the first of two equal runes")
                .isEqualTo(1);
        assertThat(new Forgemagic(List.of(bigWisdom, SA), 1).unitWeight(WISDOM)).isEqualTo(6);
        assertThat(new Forgemagic(List.of(SA, bigWisdom), 1).unitWeight(WISDOM)).isEqualTo(6);
    }

    @Test
    void theChanceFollowsTheWeightOfTheItemAndOfTheRune() {
        assertThat(generous.chance(HAT, hat(15, 5), FO)).as("room left under the maximum").isEqualTo(58);
        assertThat(generous.chance(HAT, hat(15, 9), FO)).as("one point under the maximum").isEqualTo(41);
        assertThat(generous.chance(HAT, hat(15, 10), FO)).as("at the maximum: over-max").isEqualTo(5);
        assertThat(generous.chance(HAT, hat(15, 5), SA)).as("the hat has no wisdom: exotic").isEqualTo(7);
    }

    @Test
    void theRollSeparatesCriticalNeutralAndFailure() {
        List<ItemEffect> critical = List.of(ItemEffect.fixed(VITALITY, 15), ItemEffect.fixed(STRENGTH, 6));
        List<ItemEffect> neutral = List.of(ItemEffect.fixed(VITALITY, 12), ItemEffect.fixed(STRENGTH, 6));

        Forgemagic.Result best = generous.applyRune(HAT, hat(15, 5), FO, rolling(28));
        Forgemagic.Result justNeutral = generous.applyRune(HAT, hat(15, 5), FO, rolling(29));
        Forgemagic.Result lastSuccess = generous.applyRune(HAT, hat(15, 5), FO, rolling(57));
        Forgemagic.Result failed = generous.applyRune(HAT, hat(15, 5), FO, rolling(58));

        assertThat(best).isEqualTo(new Forgemagic.Result(Forgemagic.Outcome.CRITICAL_SUCCESS, critical, false));
        assertThat(justNeutral).isEqualTo(new Forgemagic.Result(Forgemagic.Outcome.NEUTRAL_SUCCESS, neutral, true));
        assertThat(lastSuccess).isEqualTo(justNeutral);
        assertThat(failed).as("the lost vitality fills the well").isEqualTo(new Forgemagic.Result(
                Forgemagic.Outcome.FAILURE, List.of(ItemEffect.fixed(VITALITY, 12), ItemEffect.fixed(STRENGTH, 5),
                ItemEffect.fixed(ItemEffect.FORGE_WELL, 1)), true));
        assertThat(best.succeeded()).isTrue();
        assertThat(justNeutral.succeeded()).isTrue();
        assertThat(failed.succeeded()).isFalse();
    }

    @Test
    void aWellAsHeavyAsTheRunePaysForIt() {
        List<ItemEffect> withWell = List.of(ItemEffect.fixed(VITALITY, 15), ItemEffect.fixed(STRENGTH, 5),
                ItemEffect.fixed(ItemEffect.FORGE_WELL, 1));

        Forgemagic.Result failed = generous.applyRune(HAT, withWell, FO, rolling(99));
        Forgemagic.Result succeeded = generous.applyRune(HAT, withWell, FO, rolling(57));

        assertThat(failed).isEqualTo(new Forgemagic.Result(Forgemagic.Outcome.FAILURE, hat(15, 5), false));
        assertThat(succeeded).as("paid by the well, so no loss even on a high roll")
                .isEqualTo(new Forgemagic.Result(Forgemagic.Outcome.CRITICAL_SUCCESS, hat(15, 6), false));
    }

    @Test
    void aBonusGrowsItsEffectAfterCancellingTheOppositeMalus() {
        assertThatThrownBy(() -> Forgemagic.withBonus(hat(15, 5), STRENGTH, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(Forgemagic.withBonus(hat(15, 5), STRENGTH, 1)).isEqualTo(hat(15, 6));
        assertThat(Forgemagic.withBonus(hat(15, 5), WISDOM, 2)).containsExactly(ItemEffect.fixed(VITALITY, 15),
                ItemEffect.fixed(STRENGTH, 5), ItemEffect.fixed(WISDOM, 2));
        assertThat(Forgemagic.withBonus(List.of(ItemEffect.fixed(REMOVE_STRENGTH, 3)), STRENGTH, 5))
                .containsExactly(ItemEffect.fixed(STRENGTH, 2));
        assertThat(Forgemagic.withBonus(List.of(ItemEffect.fixed(REMOVE_STRENGTH, 5)), STRENGTH, 3))
                .containsExactly(ItemEffect.fixed(REMOVE_STRENGTH, 2));
        assertThat(Forgemagic.withBonus(List.of(ItemEffect.fixed(REMOVE_STRENGTH, 3), ItemEffect.fixed(VITALITY, 1)),
                STRENGTH, 3)).containsExactly(ItemEffect.fixed(VITALITY, 1));
        assertThat(Forgemagic.withBonus(List.of(ItemEffect.fixed(REMOVE_STRENGTH, 1),
                ItemEffect.fixed(REMOVE_STRENGTH, 2), ItemEffect.fixed(STRENGTH, 4)), STRENGTH, 4))
                .as("every malus line goes first").containsExactly(ItemEffect.fixed(STRENGTH, 5));
    }
}
