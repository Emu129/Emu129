package fr.emu129.domain.bot;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.bot.BotSettings.Problem;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterId;

class BotSettingsTest {

    private static final BotSettings ON = BotSettings.DEFAULT.switched(true);

    private static BotSettings with(BotPopulation population) {
        return new BotSettings(true, population, ON.zones(), ON.activities(), 1, 60, ON.breeds(), false, BotHabits.DEFAULT);
    }

    private static BotPopulation fixed(int count, int cap, List<Integer> hours) {
        return new BotPopulation(BotPopulation.Mode.FIXED, count, 0, cap, hours);
    }

    @Test
    void theDefaultsAreOffAndReadyToUse() {
        assertThat(BotSettings.DEFAULT.enabled()).isFalse();
        assertThat(ON.problems()).isEmpty();
    }

    @Test
    void whatCannotWorkIsRefused() {
        assertThat(with(fixed(-1, 10, BotPopulation.allDay())).problems()).containsExactly(Problem.INVALID_POPULATION);
        assertThat(with(fixed(1, -1, BotPopulation.allDay())).problems()).containsExactly(Problem.INVALID_POPULATION);
        assertThat(with(fixed(1, BotPopulation.MAX_BOTS + 1, BotPopulation.allDay())).problems())
                .containsExactly(Problem.INVALID_POPULATION);
        assertThat(with(fixed(1, 1, List.of(100))).problems()).containsExactly(Problem.INVALID_HOURS);
        assertThat(with(fixed(1, 1, Collections.nCopies(24, 101))).problems()).containsExactly(Problem.INVALID_HOURS);
        assertThat(new BotSettings(true, ON.population(), Map.of(BotZone.ASTRUB, -5), ON.activities(), 30, 20,
                ON.breeds(), false, new BotHabits(101, true, true, -1)).problems()).containsExactly(
                Problem.INVALID_WEIGHT, Problem.INVALID_LEVELS, Problem.INVALID_HELP, Problem.INVALID_TRADE);
        assertThat(ON.watched(new BotWatch(true, 19, false, 1)).problems()).containsExactly(Problem.INVALID_WATCH);
        assertThat(ON.watched(new BotWatch(true, 1_001, false, 1)).problems()).containsExactly(Problem.INVALID_WATCH);
        assertThat(ON.watched(new BotWatch(true, 20, false, 51)).problems()).containsExactly(Problem.INVALID_WATCH);
        assertThat(ON.watched(new BotWatch(true, 1_000, true, 50)).problems()).isEmpty();
    }

    @Test
    void onlyEnabledBotsNeedAZoneAnActivityAndABreed() {
        BotSettings empty = new BotSettings(true, ON.population(), Map.of(BotZone.ASTRUB, 0), Map.of(), 1, 60, Set.of(),
                false, BotHabits.DEFAULT);
        assertThat(empty.problems()).containsExactly(Problem.NO_ZONE, Problem.NO_ACTIVITY, Problem.NO_BREED);
        assertThat(empty.switched(false).problems()).isEmpty();
    }

    @Test
    void thePopulationFollowsTheHourThePlayersAndTheCap() {
        List<Integer> evening = new ArrayList<>(Collections.nCopies(24, 50));
        evening.set(21, 100);
        assertThat(fixed(30, 100, evening).target(0, 21)).isEqualTo(30);
        assertThat(fixed(30, 100, evening).target(0, 8)).isEqualTo(15);
        assertThat(fixed(30, 10, evening).target(0, 21)).isEqualTo(10);

        BotPopulation ratio = new BotPopulation(BotPopulation.Mode.RATIO, 0, 150, 20, BotPopulation.allDay());
        assertThat(ratio.target(0, 12)).isZero();
        assertThat(ratio.target(3, 12)).isEqualTo(5);
        assertThat(ratio.target(1_000, 12)).isEqualTo(20);
    }

    @Test
    void weightsDecideOfTheChoice() {
        SplittableRandom random = new SplittableRandom(1);
        assertThat(WeightedChoice.among(Map.of(), random)).isEmpty();
        Map<BotZone, Integer> weights = Map.of(BotZone.ASTRUB, 90, BotZone.BONTA, 10);
        long inAstrub = IntStream.range(0, 1_000)
                .filter(draw -> WeightedChoice.among(weights, random).orElseThrow() == BotZone.ASTRUB).count();
        assertThat(inAstrub).isBetween(850L, 950L);
    }

    @Test
    void namesAreThoseAPlayerCouldChoose() {
        BotNames names = new BotNames(new SplittableRandom(1));
        assertThat(Stream.generate(names::next).limit(500).distinct().count()).isGreaterThan(450);
    }

    @Test
    void botsHaveTheirOwnIdentifiers() {
        assertThat(new CharacterId(1).isBot()).isFalse();
        assertThat(new CharacterId(CharacterId.FIRST_BOT).isBot()).isTrue();
        assertThat(ON.breeds()).isEqualTo(EnumSet.allOf(Breed.class));
    }

    private static Set<BotSettings.Problem> problemsOf(BotTalk talk) {
        return new BotSettings(true, ON.population(), ON.zones(), ON.activities(), 1, 10, ON.breeds(), false,
                BotHabits.DEFAULT.talking(talk)).problems();
    }

    private static BotTalk saying(String... phrases) {
        return new BotTalk(10, Map.of(BotTopic.MAP, List.of(phrases)));
    }

    @Test
    void theirPhrasesAreCleanedAndNeverHoldALink() {
        assertThat(saying(" Salut ", "", "Salut").phrasesAbout(BotTopic.MAP)).containsExactly("Salut");
        assertThat(saying().phrasesAbout(BotTopic.REPLY)).isEmpty();
        assertThat(problemsOf(BotTalk.DEFAULT)).isEmpty();
        assertThat(problemsOf(saying("Ah bon... d'accord", "10.5 kamas"))).isEmpty();
        for (String forbidden : List.of("https://a.b", "va sur www.kamas", "kamas-gratuits.com", "<b>",
                "a\tb", "a".repeat(201))) {
            assertThat(problemsOf(saying(forbidden))).as(forbidden).containsExactly(BotSettings.Problem.INVALID_PHRASE);
        }
        assertThat(problemsOf(new BotTalk(601, Map.of()))).containsExactly(BotSettings.Problem.INVALID_FREQUENCY);
        assertThat(problemsOf(new BotTalk(-1, Map.of()))).containsExactly(BotSettings.Problem.INVALID_FREQUENCY);
    }

    @Test
    void theyGoWhereTheirLevelTakesThem() {
        BotSettings everywhere = new BotSettings(true, ON.population(), Map.of(BotZone.INCARNAM, 1, BotZone.ASTRUB, 2,
                BotZone.AMAKNA, 3, BotZone.OTOMAI, 4), ON.activities(), 1, 60, ON.breeds(), false, BotHabits.DEFAULT);
        assertThat(everywhere.zonesFor(BotActivity.FIGHT, 1)).isEqualTo(Map.of(BotZone.INCARNAM, 1, BotZone.ASTRUB, 2));
        assertThat(everywhere.zonesFor(BotActivity.FIGHT, 50)).isEqualTo(Map.of(BotZone.AMAKNA, 3, BotZone.OTOMAI, 4));
        assertThat(everywhere.zonesFor(BotActivity.CHAT, 50)).as("he still has friends in town")
                .containsOnlyKeys(BotZone.ASTRUB, BotZone.AMAKNA, BotZone.OTOMAI);
        assertThat(everywhere.zonesFor(BotActivity.FIGHT, 150)).containsOnlyKeys(BotZone.OTOMAI);
    }

    @Test
    void withoutAnyZoneOfTheirLevelTheyTakeTheClosestOne() {
        BotSettings far = new BotSettings(true, ON.population(), Map.of(BotZone.OTOMAI, 1, BotZone.BONTA, 1),
                ON.activities(), 1, 60, ON.breeds(), false, BotHabits.DEFAULT);
        assertThat(far.zonesFor(BotActivity.FIGHT, 1)).containsOnlyKeys(BotZone.BONTA);
        BotSettings beginners = new BotSettings(true, ON.population(), Map.of(BotZone.INCARNAM, 1), ON.activities(), 1,
                60, ON.breeds(), false, BotHabits.DEFAULT);
        assertThat(beginners.zonesFor(BotActivity.STROLL, 60)).containsOnlyKeys(BotZone.INCARNAM);
    }

    @Test
    void theirExperienceKeepsWithinReason() {
        assertThat(ON.growing(new BotGrowth(true, 0, false)).problems()).containsExactly(Problem.INVALID_GROWTH);
        assertThat(ON.growing(new BotGrowth(true, 1_001, false)).problems()).containsExactly(Problem.INVALID_GROWTH);
        assertThat(ON.growing(new BotGrowth(false, 1_000, false)).problems()).isEmpty();
    }

    @Test
    void theChancesOfABandAreAPercentage() {
        for (int percent : new int[]{-1, 101}) {
            assertThat(new BotSettings(true, ON.population(), ON.zones(), ON.activities(), 1, 60, ON.breeds(), false,
                    BotHabits.DEFAULT.grouping(percent)).problems()).containsExactly(Problem.INVALID_HELP);
        }
        assertThat(new BotSettings(true, ON.population(), ON.zones(), ON.activities(), 1, 60, ON.breeds(), false,
                BotHabits.DEFAULT.helping(5).grouping(100)).habits()).extracting(BotHabits::helpPercent,
                BotHabits::groupPercent).containsExactly(5, 100);
    }

    @Test
    void aPlayerNeverLeadsMoreThanATeam() {
        for (int followers : new int[]{-1, 8}) {
            assertThat(BotHabits.DEFAULT.escorting(followers).hasValidHelp()).isFalse();
        }
        assertThat(BotHabits.DEFAULT.escorting(0).hasValidHelp()).isTrue();
        assertThat(BotHabits.DEFAULT.escorting(7).hasValidHelp()).isTrue();
        assertThat(BotHabits.DEFAULT.followers()).isEqualTo(3);
        assertThat(BotHabits.DEFAULT.escorting(5).helping(1).grouping(2).trading(true, true, 3).followers()).isEqualTo(5);
    }

    @Test
    void someArePlayingMoreThanOthers() {
        Map<BotPace, Long> paces = LongStream.range(0, 100)
                .mapToObj(rank -> BotPace.of(new CharacterId(CharacterId.FIRST_BOT + rank)))
                .collect(Collectors.groupingBy(pace -> pace, Collectors.counting()));
        assertThat(paces).isEqualTo(Map.of(BotPace.ASSIDUOUS, 20L, BotPace.REGULAR, 50L, BotPace.CASUAL, 30L));
        assertThat(BotPace.ASSIDUOUS.stayOf(60)).isGreaterThan(BotPace.REGULAR.stayOf(60))
                .isGreaterThan(BotPace.CASUAL.stayOf(60));
        assertThat(BotPace.CASUAL.impatienceAfter(100)).isLessThan(BotPace.ASSIDUOUS.impatienceAfter(100));
    }
}
