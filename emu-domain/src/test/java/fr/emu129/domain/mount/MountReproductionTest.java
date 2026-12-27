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
import java.util.Set;
import java.util.SplittableRandom;
import java.util.TreeMap;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.ExperienceTable;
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
                MountPlace.EQUIPPED, OptionalInt.empty(), false).with(IN_LOVE);
    }

    private static Ancestry ancestry(Integer... first) {
        List<Integer> races = new ArrayList<>(List.of(first));
        races.addAll(Collections.nCopies(Ancestry.SIZE - first.length, 0));
        return new Ancestry(races);
    }

    private static MountParent parent(int race, Ancestry ancestry, MountAbility... abilities) {
        return new MountParent(race, ancestry, Set.of(abilities));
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
        assertThat(female.breeding().pregnancy()).contains(new Pregnancy(NOW, parent(10, ancestry(18, 20))));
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
        assertThat(Ancestry.ofChild(parent(50, father), parent(60, mother)).races())
                .containsExactly(50, 60, 1, 2, 21, 22, 3, 4, 5, 6, 23, 24, 25, 26);
    }

    private static Map<Integer, Integer> children(MountParent father, int mother, int draws) {
        SplittableRandom random = new SplittableRandom(5);
        Map<Integer, Integer> drawn = new HashMap<>();
        for (int i = 0; i < draws; i++) {
            drawn.merge(CROSSINGS.drawChild(father, parent(mother, Ancestry.UNKNOWN), random), 1, Integer::sum);
        }
        return drawn;
    }

    @Test
    void pureParentsAlwaysGiveTheirCrossing() {
        assertThat(children(parent(20, Ancestry.UNKNOWN), 10, 100)).containsOnlyKeys(38);
        assertThat(children(parent(10, Ancestry.UNKNOWN), 10, 100)).containsOnlyKeys(10);
        assertThat(children(parent(1, Ancestry.UNKNOWN), 6, 100)).as("wild parents have tamed children").containsOnlyKeys(38);
        assertThat(children(parent(10, Ancestry.UNKNOWN), 18, 1_000)).as("no crossing: one or the other")
                .containsOnlyKeys(10, 18);
    }

    @Test
    void ancestorsWeighOnTheRaceOfTheChildren() {
        // Le père transmet sa race (33), ou celle de son père (25) ou de sa mère (25).
        Map<Integer, Integer> drawn = children(parent(38, ancestry(10, 18)), 20, 8_300);
        assertThat(drawn).containsOnlyKeys(38, 20, 33);
        assertThat(drawn.get(33)).as("18 x 20").isBetween(2_300, 2_700);
        assertThat(drawn.get(38)).as("10 x 20, and half of 38 or 20").isBetween(3_900, 4_400);
        assertThat(drawn.get(20)).isBetween(1_450, 1_850);
    }

    @Test
    void aPredisposedParentPassesItsOwnRaceMoreOften() {
        Map<Integer, Integer> drawn = children(parent(38, ancestry(10, 18), MountAbility.GENETIC), 20, 11_600);
        assertThat(drawn.get(33)).as("25 out of 116 instead of 83").isBetween(2_300, 2_700);
    }

    private static Map<Integer, Integer> litters(MountParent father, MountParent mother) {
        SplittableRandom random = new SplittableRandom(6);
        Map<Integer, Integer> sizes = new TreeMap<>();
        for (int i = 0; i < 1_700; i++) {
            sizes.merge(Heredity.drawLitter(father, mother, random), 1, Integer::sum);
        }
        return sizes;
    }

    @Test
    void prolificParentsHaveLargerLitters() {
        MountParent ordinary = parent(10, Ancestry.UNKNOWN);
        MountParent prolific = parent(10, Ancestry.UNKNOWN, MountAbility.PROLIFIC);
        Map<Integer, Integer> sizes = litters(ordinary, ordinary);
        assertThat(sizes).containsOnlyKeys(1, 2, 3);
        assertThat(sizes.get(1)).isBetween(920, 1_080);
        assertThat(sizes.get(3)).isBetween(60, 140);
        assertThat(litters(prolific, ordinary)).containsOnlyKeys(2, 3, 4);
        assertThat(litters(ordinary, prolific)).containsOnlyKeys(2, 3, 4);
        assertThat(litters(prolific, prolific)).containsOnlyKeys(4, 6, 8);
    }

    private static Map<MountAbility, Integer> abilities(MountParent father, MountParent mother) {
        SplittableRandom random = new SplittableRandom(7);
        Map<MountAbility, Integer> drawn = new TreeMap<>();
        for (int i = 0; i < 23_100; i++) {
            Heredity.drawAbilities(father, mother, random).forEach(ability -> drawn.merge(ability, 1, Integer::sum));
        }
        return drawn;
    }

    @Test
    void anAbilityAppearsByChanceOrComesFromAParent() {
        MountParent ordinary = parent(10, Ancestry.UNKNOWN);
        Map<MountAbility, Integer> spontaneous = abilities(ordinary, ordinary);
        assertThat(spontaneous).hasSize(8).doesNotContainKey(MountAbility.CHAMELEON);
        assertThat(spontaneous.values().stream().mapToInt(Integer::intValue).sum()).as("one in 21")
                .isBetween(1_000, 1_200);
        assertThat(abilities(parent(10, Ancestry.UNKNOWN, MountAbility.CHAMELEON), ordinary)
                .get(MountAbility.CHAMELEON)).as("one in 11").isBetween(1_950, 2_250);
        assertThat(abilities(ordinary, parent(10, Ancestry.UNKNOWN, MountAbility.CHAMELEON, MountAbility.GENETIC))
                .get(MountAbility.CHAMELEON)).as("two in 11, shared by two abilities").isBetween(1_950, 2_250);
    }

    private static MountGauges trained(BreedingItemKind kind, int serenity, MountAbility ability) {
        MountGauges young = new MountGauges(0, 100, 0, 0, serenity, 0, NOW);
        return mount(GINGER, Gender.MALE, 1).withAbility(ability, true).with(young)
                .using(new BreedingItem(1, kind, 1_500), NOW).orElseThrow().gauges();
    }

    @Test
    void abilitiesHelpInThePaddockAndOnTheRoad() {
        Mount plain = mount(GINGER, Gender.MALE, 10);
        Mount tireless = plain.withAbility(MountAbility.TIRELESS, true);
        assertThat(tireless.maxEnergy()).isEqualTo(2 * plain.maxEnergy());
        assertThat(tireless.with(MountGauges.ADULT.withEnergy(0)).fed(10).gauges().energy()).isEqualTo(20);
        assertThat(tireless.withAbility(MountAbility.TIRELESS, false)).isEqualTo(plain);
        assertThat(plain.maxPods()).isEqualTo(650);
        assertThat(plain.withAbility(MountAbility.CARRIER, true).maxPods()).isEqualTo(750);

        ExperienceTable table = ExperienceTable.of(Map.of(1, 0L, 2, 100L, 3, 200L));
        Mount wise = mount(GINGER, Gender.MALE, 1).withAbility(MountAbility.WISE, true);
        assertThat(wise.gainingExperience(100, table).level()).isEqualTo(3);

        assertThat(trained(BreedingItemKind.LIGHTNING_THROWER, -50, MountAbility.ENDURING).stamina()).isEqualTo(30);
        assertThat(trained(BreedingItemKind.LIGHTNING_THROWER, -50, MountAbility.LOVING).stamina()).isEqualTo(15);
        assertThat(trained(BreedingItemKind.DRAGOBUTT, 50, MountAbility.LOVING).love()).isEqualTo(30);
        assertThat(trained(BreedingItemKind.DRINKING_TROUGH, 0, MountAbility.PRECOCIOUS).maturity()).isEqualTo(106);
        assertThat(trained(BreedingItemKind.MANGER, 0, MountAbility.TIRELESS).energy()).isEqualTo(6);
    }
}
