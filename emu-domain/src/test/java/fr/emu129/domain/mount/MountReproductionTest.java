package fr.emu129.domain.mount;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.SplittableRandom;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Gender;

/** Fécondité, gestation, généalogie et croisements des dragodindes. */
class MountReproductionTest {

    private static final Instant NOW = Instant.parse("2026-12-14T12:00:00Z");
    private static final MountModel GINGER = new MountModel(10, "Dragodinde Rousse", 7810, List.of());
    private static final MountModel WILD_ALMOND = new MountModel(1, "Dragodinde Amande Sauvage", 7807, List.of());
    private static final MountGauges IN_LOVE = MountGauges.ADULT.withLove(8_000).withStamina(7_500);
    private static final MountCrossings CROSSINGS = new MountCrossings(
            List.of(new MountCrossings.Crossing(10, 20, 38), new MountCrossings.Crossing(18, 20, 33)));

    private static Mount mount(MountModel model, Gender gender, int level) {
        return new Mount(new MountId(1), new CharacterId(1), model, Mount.DEFAULT_NAME, gender, level, 0,
                MountPlace.EQUIPPED, OptionalInt.empty(), false, false).with(IN_LOVE);
    }

    private static Ancestry ancestry(Integer... first) {
        List<Integer> races = new ArrayList<>(List.of(first));
        races.addAll(Collections.nCopies(Ancestry.SIZE - first.length, 0));
        return new Ancestry(races);
    }

    @Test
    void aFertileMountIsAdultLovingEnduringAndTrained() {
        Mount male = mount(GINGER, Gender.MALE, 5);
        assertThat(male.fertile()).isTrue();
        assertThat(mount(GINGER, Gender.MALE, 4).fertile()).isFalse();
        assertThat(mount(WILD_ALMOND, Gender.MALE, 1).fertile()).as("a wild one needs no training").isTrue();
        assertThat(male.with(IN_LOVE.withLove(7_499)).fertile()).isFalse();
        assertThat(male.with(IN_LOVE.withStamina(7_499)).fertile()).isFalse();
        assertThat(male.with(IN_LOVE.withMaturity(999)).fertile()).isFalse();
        assertThat(male.castrated().fertile()).isFalse();
        assertThat(male.with(new Breeding(false, 20, Ancestry.UNKNOWN, Optional.empty())).fertile()).isFalse();
        assertThat(male.canMateWith(mount(GINGER, Gender.FEMALE, 5))).isTrue();
        assertThat(male.canMateWith(mount(GINGER, Gender.MALE, 5))).isFalse();
        assertThat(male.using(new BreedingItem(1, BreedingItemKind.STROKER, 10), NOW)).as("its mind is elsewhere")
                .isEmpty();
    }

    @Test
    void matingCostsLoveAndStaminaAndStartsTheGestation() {
        Mount male = mount(GINGER, Gender.MALE, 5).with(Breeding.newborn(ancestry(18, 20)));
        Mount female = mount(GINGER, Gender.FEMALE, 5).fertilizedBy(male, NOW);

        assertThat(male.havingMated().breeding().reproductions()).isEqualTo(1);
        assertThat(female.gauges().love()).isEqualTo(500);
        assertThat(female.gauges().stamina()).isZero();
        assertThat(female.breeding().pregnancy()).contains(new Pregnancy(NOW, 10, ancestry(18, 20)));
        assertThat(female.with(IN_LOVE).fertile()).as("already pregnant").isFalse();
        assertThat(female.breeding().reproductions()).as("counted at birth").isZero();
        assertThat(female.delivered().breeding().reproductions()).isEqualTo(1);
        assertThat(female.delivered().breeding().pregnancy()).isEmpty();
    }

    @Test
    void gestationLastsLongerWithEachGeneration() {
        assertThat(GINGER.gestation()).isEqualTo(Duration.ofHours(48));
        assertThat(new MountModel(35, "x", 1, List.of(), 10, 10_000).gestation()).isEqualTo(Duration.ofHours(156));

        Mount female = mount(GINGER, Gender.FEMALE, 5).fertilizedBy(mount(GINGER, Gender.MALE, 5), NOW);
        Instant term = NOW.plus(Duration.ofHours(48));
        assertThat(female.pregnancyAt(term.minusSeconds(1))).contains(Pregnancy.Stage.GESTATION);
        assertThat(female.pregnancyAt(term)).contains(Pregnancy.Stage.DUE);
        assertThat(female.pregnancyAt(term.plus(Duration.ofDays(7)).minusSeconds(1))).contains(Pregnancy.Stage.DUE);
        assertThat(female.pregnancyAt(term.plus(Duration.ofDays(7)))).contains(Pregnancy.Stage.TOO_LATE);
        assertThat(female.readyToDeliver(NOW).pregnancyAt(NOW)).contains(Pregnancy.Stage.DUE);
        assertThat(mount(GINGER, Gender.FEMALE, 5).pregnancyAt(NOW)).isEmpty();
    }

    @Test
    void aChildRemembersThreeGenerations() {
        Ancestry father = new Ancestry(IntStream.rangeClosed(1, 14).boxed().toList());
        Ancestry mother = new Ancestry(IntStream.rangeClosed(21, 34).boxed().toList());
        assertThat(Ancestry.ofChild(50, father, 60, mother).races())
                .containsExactly(50, 60, 1, 2, 21, 22, 3, 4, 5, 6, 23, 24, 25, 26);
    }

    private static Map<Integer, Integer> children(int father, Ancestry fatherAncestry, int mother, int draws) {
        SplittableRandom random = new SplittableRandom(5);
        Map<Integer, Integer> drawn = new HashMap<>();
        for (int i = 0; i < draws; i++) {
            drawn.merge(CROSSINGS.drawChild(father, fatherAncestry, mother, Ancestry.UNKNOWN, random), 1, Integer::sum);
        }
        return drawn;
    }

    @Test
    void pureParentsAlwaysGiveTheirCrossing() {
        assertThat(children(20, Ancestry.UNKNOWN, 10, 100)).containsOnlyKeys(38);
        assertThat(children(10, Ancestry.UNKNOWN, 10, 100)).containsOnlyKeys(10);
        assertThat(children(1, Ancestry.UNKNOWN, 6, 100)).as("wild parents have tamed children").containsOnlyKeys(38);
        assertThat(children(10, Ancestry.UNKNOWN, 18, 1_000)).as("no crossing: one or the other")
                .containsOnlyKeys(10, 18);
    }

    @Test
    void ancestorsWeighOnTheRaceOfTheChildren() {
        // Le père transmet sa race (33), ou celle de son père (25) ou de sa mère (25).
        Map<Integer, Integer> drawn = children(38, ancestry(10, 18), 20, 8_300);
        assertThat(drawn).containsOnlyKeys(38, 20, 33);
        assertThat(drawn.get(33)).as("18 x 20").isBetween(2_300, 2_700);
        assertThat(drawn.get(38)).as("10 x 20, and half of 38 or 20").isBetween(3_900, 4_400);
        assertThat(drawn.get(20)).isBetween(1_450, 1_850);
    }
}
