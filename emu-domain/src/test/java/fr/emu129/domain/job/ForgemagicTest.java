package fr.emu129.domain.job;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.random.RandomGenerator;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;

/** Runes, puits et potions sur une coiffe (vitalité et force) et une dague. */
class ForgemagicTest {

    private static final int STRENGTH = 118;
    private static final int WISDOM = 124;
    private static final int VITALITY = 125;
    private static final int REMOVE_STRENGTH = 157;
    private static final ForgeRune FO = new ForgeRune(1519, STRENGTH, 1, 1);
    private static final ForgeRune VI = new ForgeRune(1523, VITALITY, 3, 1);
    private static final ForgeRune SA = new ForgeRune(1521, WISDOM, 1, 6);
    private static final ItemTemplate HAT = new ItemTemplate(8243, "Coiffe", 16, ItemSuperType.HAT, 10, 5, 100,
            List.of(new ItemEffect(VITALITY, 10, 20), new ItemEffect(STRENGTH, 5, 10)));

    private final Forgemagic forgemagic = new Forgemagic(List.of(FO, VI, SA, new ForgeRune(1554, VITALITY, 30, 10)),
            1);

    /** Un tirage qui renvoie toujours la même valeur (bornée). */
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
    void eachPointWeighsAsMuchAsInTheSmallestRuneOfItsEffect() {
        assertThat(forgemagic.unitWeight(STRENGTH)).isEqualTo(1);
        assertThat(forgemagic.unitWeight(VITALITY)).isEqualTo(1.0 / 3);
        assertThat(forgemagic.unitWeight(110)).as("no rune gives life").isZero();
    }

    @Test
    void exoticAndOvermaxedEffectsAreHarderToAdd() {
        int normal = forgemagic.chance(HAT, hat(15, 5), FO);
        assertThat(normal).isBetween(2, 99);
        assertThat(forgemagic.chance(HAT, hat(15, 10), FO)).isLessThan(normal);
        assertThat(forgemagic.chance(HAT, hat(15, 5), SA)).as("the hat has no wisdom").isLessThan(normal);
    }

    @Test
    void aCriticalSuccessAddsTheRuneWithoutLoss() {
        Forgemagic.Result result = forgemagic.applyRune(HAT, hat(15, 5), FO, rolling(0));

        assertThat(result.outcome()).isEqualTo(Forgemagic.Outcome.CRITICAL_SUCCESS);
        assertThat(result.effects()).containsExactly(ItemEffect.fixed(VITALITY, 15), ItemEffect.fixed(STRENGTH, 6));
        assertThat(result.lostPower()).isFalse();
    }

    @Test
    void aNeutralSuccessCostsOtherEffectsTheWeightOfTheRune() {
        int chance = forgemagic.chance(HAT, hat(15, 5), FO);
        Forgemagic.Result result = forgemagic.applyRune(HAT, hat(15, 5), FO, rolling(chance - 1));

        assertThat(result.outcome()).isEqualTo(Forgemagic.Outcome.NEUTRAL_SUCCESS);
        assertThat(result.effects()).as("3 vitality weigh as much as 1 strength")
                .containsExactly(ItemEffect.fixed(VITALITY, 12), ItemEffect.fixed(STRENGTH, 6));
        assertThat(Forgemagic.wellOf(result.effects())).isZero();
    }

    @Test
    void aFailureCostsWeightThatFillsTheWellWhichThenPaysForTheNextFailure() {
        Forgemagic.Result failed = forgemagic.applyRune(HAT, hat(15, 5), SA, rolling(99));

        assertThat(failed.outcome()).isEqualTo(Forgemagic.Outcome.FAILURE);
        assertThat(failed.lostPower()).isTrue();
        assertThat(failed.effects()).as("5 strength, then 3 vitality: 6 weight lost").containsExactly(
                ItemEffect.fixed(VITALITY, 12), ItemEffect.fixed(ItemEffect.FORGE_WELL, 6));

        Forgemagic.Result paid = forgemagic.applyRune(HAT, failed.effects(), SA, rolling(99));
        assertThat(paid.outcome()).isEqualTo(Forgemagic.Outcome.FAILURE);
        assertThat(paid.lostPower()).isFalse();
        assertThat(paid.effects()).filteredOn(effect -> !effect.isHidden())
                .isEqualTo(failed.effects().stream().filter(effect -> !effect.isHidden()).toList());
        assertThat(Forgemagic.wellOf(paid.effects())).isEqualTo(Forgemagic.wellOf(failed.effects()) - 6);
    }

    @Test
    void aRuneFirstReducesTheOppositeMalus() {
        List<ItemEffect> cursed = List.of(ItemEffect.fixed(VITALITY, 15), ItemEffect.fixed(REMOVE_STRENGTH, 1));

        Forgemagic.Result once = forgemagic.applyRune(HAT, cursed, FO, rolling(0));
        assertThat(once.effects()).containsExactly(ItemEffect.fixed(VITALITY, 15));
        Forgemagic.Result twice = forgemagic.applyRune(HAT, once.effects(), FO, rolling(0));
        assertThat(twice.effects()).containsExactly(ItemEffect.fixed(VITALITY, 15), ItemEffect.fixed(STRENGTH, 1));
    }

    @Test
    void potionsTurnNeutralDamageIntoElementalDamage() {
        ForgePotion spark = new ForgePotion(1333, 99, 1);
        ForgePotion fire = new ForgePotion(1345, 99, 50);
        List<ItemEffect> dagger = List.of(new ItemEffect(100, 4, 10), ItemEffect.fixed(STRENGTH, 5));

        assertThat(Forgemagic.withPotion(dagger, spark)).hasValue(List.of(new ItemEffect(99, 2, 5),
                ItemEffect.fixed(STRENGTH, 5)));
        assertThat(Forgemagic.withPotion(dagger, fire)).hasValue(List.of(new ItemEffect(99, 3, 8),
                ItemEffect.fixed(STRENGTH, 5)));
        assertThat(Forgemagic.withPotion(List.of(ItemEffect.fixed(STRENGTH, 5)), spark)).isEmpty();
        assertThat(Forgemagic.withPotion(List.of(new ItemEffect(95, 41, 60)), fire))
                .as("a potion leaves life steal alone").isEmpty();
        assertThat(Forgemagic.potionChance(100, 20, spark)).isEqualTo(83);
        assertThat(Forgemagic.potionChance(1, 100, fire)).isZero();
        assertThat(Forgemagic.potionChance(40, 100, fire)).isEqualTo(8);
        assertThat(Forgemagic.potionChance(100, 0, spark)).as("never above 100 - level / 20").isEqualTo(95);
    }

    @Test
    void gameMastersChangeTheElementOfNeutralDamageAndLifeSteal() {
        List<ItemEffect> sword = List.of(new ItemEffect(95, 41, 60), new ItemEffect(100, 4, 10),
                new ItemEffect(94, 1, 2), ItemEffect.fixed(STRENGTH, 5));

        assertThat(Forgemagic.withElement(sword, new ForgePotion(0, 99, 50))).hasValue(List.of(
                new ItemEffect(94, 34, 51), new ItemEffect(99, 3, 8), new ItemEffect(94, 1, 2),
                ItemEffect.fixed(STRENGTH, 5)));
        assertThat(Forgemagic.withElement(sword.subList(0, 1), new ForgePotion(0, 96, 1)))
                .as("water").hasValue(List.of(new ItemEffect(91, 20, 30)));
        assertThat(Forgemagic.withElement(sword.subList(0, 1), new ForgePotion(0, 97, 1)))
                .as("earth").hasValue(List.of(new ItemEffect(92, 20, 30)));
        assertThat(Forgemagic.withElement(sword.subList(0, 1), new ForgePotion(0, 98, 1)))
                .as("air").hasValue(List.of(new ItemEffect(93, 20, 30)));
        assertThat(Forgemagic.withElement(sword.subList(2, 4), new ForgePotion(0, 99, 50))).isEmpty();
    }
}
