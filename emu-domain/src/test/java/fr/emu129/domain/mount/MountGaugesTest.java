package fr.emu129.domain.mount;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Les jauges d'une dragodinde : bornes, repos, humeur devant chaque objet d'élevage, ardeur quand elle fatigue. */
class MountGaugesTest {

    private static final Instant NOW = Instant.parse("2026-01-01T12:00:00Z");
    private static final int MAX_ENERGY = 1_000;
    private static final int MAX_MATURITY = 500;

    private static MountGauges gauges(int serenity) {
        return new MountGauges(100, 100, 100, 100, serenity, 0, Instant.EPOCH);
    }

    private static BreedingItem item(BreedingItemKind kind) {
        return new BreedingItem(7000, kind, 10);
    }

    @Test
    void everyGaugeStaysWithinItsBounds() {
        MountGauges low = new MountGauges(-1, -1, -1, -1, -20_000, -1, NOW);
        MountGauges high = new MountGauges(5, 5, 20_000, 20_000, 20_000, 500, NOW);

        assertThat(low).isEqualTo(new MountGauges(0, 0, 0, 0, MountGauges.MIN_SERENITY, 0, Instant.EPOCH));
        assertThat(high).isEqualTo(new MountGauges(5, 5, MountGauges.MAX_STAMINA, MountGauges.MAX_LOVE,
                MountGauges.MAX_SERENITY, MountGauges.MAX_TIREDNESS, NOW));
        assertThat(high.exhausted()).isTrue();
        assertThat(high.withTiredness(MountGauges.MAX_TIREDNESS - 1, NOW).exhausted()).isFalse();
        assertThat(MountGauges.newborn(-300)).isEqualTo(new MountGauges(0, 0, 0, 0, -300, 0, Instant.EPOCH));
    }

    @Test
    void energyAndMaturityAreCappedByTheBreed() {
        MountGauges gauges = gauges(0);

        assertThat(gauges.within(100, 100)).isSameAs(gauges);
        assertThat(gauges.within(99, 100)).isEqualTo(gauges.withEnergy(99));
        assertThat(gauges.within(100, 99)).isEqualTo(gauges.withMaturity(99));
        assertThat(gauges.within(40, 30)).isEqualTo(gauges.withEnergy(40).withMaturity(30));
    }

    @Test
    void tirednessDropsByOnePointEverySixMinutes() {
        MountGauges tired = gauges(0).withTiredness(10, NOW);

        assertThat(tired.restedAt(NOW)).isSameAs(tired);
        assertThat(tired.restedAt(NOW.minusSeconds(3600))).isSameAs(tired);
        assertThat(tired.restedAt(NOW.plus(Duration.ofMinutes(5)))).isSameAs(tired);
        assertThat(tired.restedAt(NOW.plus(Duration.ofMinutes(6))))
                .isEqualTo(gauges(0).withTiredness(9, NOW.plus(Duration.ofMinutes(6))));
        assertThat(tired.restedAt(NOW.plus(Duration.ofMinutes(20))))
                .isEqualTo(gauges(0).withTiredness(7, NOW.plus(Duration.ofMinutes(18))));
        assertThat(tired.restedAt(NOW.plus(Duration.ofHours(5))).tiredness()).isZero();
        assertThat(gauges(0).restedAt(NOW)).isEqualTo(gauges(0));
    }

    @Test
    void matingCostsLoveAndStamina() {
        assertThat(gauges(0).afterMating(30)).isEqualTo(gauges(0).withLove(70).withStamina(70));
    }

    @ParameterizedTest
    @CsvSource({
        "SLAPPER, -10000, false", "SLAPPER, -9999, true",
        "STROKER, 10000, false", "STROKER, 9999, true",
        "LIGHTNING_THROWER, 1, false", "LIGHTNING_THROWER, 0, true",
        "DRAGOBUTT, -1, false", "DRAGOBUTT, 0, true",
        "DRINKING_TROUGH, 2001, false", "DRINKING_TROUGH, 2000, true",
        "DRINKING_TROUGH, -2001, false", "DRINKING_TROUGH, -2000, true",
        "MANGER, 5000, true"})
    void itsMoodDecidesWhatAnObjectGivesIt(BreedingItemKind kind, int serenity, boolean enjoyed) {
        assertThat(gauges(serenity).enjoys(kind, MAX_ENERGY, MAX_MATURITY)).isEqualTo(enjoyed);
    }

    @Test
    void aFullGaugeOrExhaustionMakesTheObjectUseless() {
        assertThat(gauges(0).withStamina(MountGauges.MAX_STAMINA)
                .enjoys(BreedingItemKind.LIGHTNING_THROWER, MAX_ENERGY, MAX_MATURITY)).isFalse();
        assertThat(gauges(0).withStamina(MountGauges.MAX_STAMINA - 1)
                .enjoys(BreedingItemKind.LIGHTNING_THROWER, MAX_ENERGY, MAX_MATURITY)).isTrue();
        assertThat(gauges(0).withLove(MountGauges.MAX_LOVE)
                .enjoys(BreedingItemKind.DRAGOBUTT, MAX_ENERGY, MAX_MATURITY)).isFalse();
        assertThat(gauges(0).withLove(MountGauges.MAX_LOVE - 1)
                .enjoys(BreedingItemKind.DRAGOBUTT, MAX_ENERGY, MAX_MATURITY)).isTrue();
        assertThat(gauges(0).enjoys(BreedingItemKind.DRINKING_TROUGH, MAX_ENERGY, 100)).isFalse();
        assertThat(gauges(0).enjoys(BreedingItemKind.DRINKING_TROUGH, MAX_ENERGY, 101)).isTrue();
        assertThat(gauges(0).enjoys(BreedingItemKind.MANGER, 100, MAX_MATURITY)).isFalse();
        assertThat(gauges(0).enjoys(BreedingItemKind.MANGER, 101, MAX_MATURITY)).isTrue();
        for (BreedingItemKind kind : BreedingItemKind.values()) {
            assertThat(gauges(0).withTiredness(MountGauges.MAX_TIREDNESS, NOW).enjoys(kind, MAX_ENERGY, MAX_MATURITY))
                    .as(kind.name()).isFalse();
        }
    }

    @Test
    void eachObjectTrainsItsGaugeAndTiresExceptTheManger() {
        assertThat(gauges(0).using(item(BreedingItemKind.SLAPPER), 10, true, NOW))
                .isEqualTo(gauges(-8).withTiredness(1, NOW));
        assertThat(gauges(0).using(item(BreedingItemKind.STROKER), 10, false, NOW))
                .isEqualTo(gauges(8).withTiredness(1, NOW));
        assertThat(gauges(0).using(item(BreedingItemKind.LIGHTNING_THROWER), 10, true, NOW))
                .isEqualTo(gauges(2).withStamina(110).withTiredness(1, NOW));
        assertThat(gauges(0).using(item(BreedingItemKind.DRAGOBUTT), 10, false, NOW))
                .isEqualTo(gauges(-2).withLove(110).withTiredness(1, NOW));
        assertThat(gauges(0).using(item(BreedingItemKind.DRINKING_TROUGH), 10, true, NOW))
                .isEqualTo(gauges(2).withMaturity(110).withTiredness(1, NOW));
        assertThat(gauges(0).using(item(BreedingItemKind.MANGER), 10, true, NOW))
                .isEqualTo(gauges(2).withEnergy(110));
    }

    @Test
    void anObjectGivesWhatItsDurabilityOrItsEfficiencySays() {
        assertThat(new BreedingItem(7604, BreedingItemKind.DRINKING_TROUGH, 9000).gain()).isEqualTo(18);
        assertThat(new BreedingItem(20288, BreedingItemKind.DRINKING_TROUGH, 2500, 100).gain()).isEqualTo(100);
        assertThatThrownBy(() -> new BreedingItem(20288, BreedingItemKind.DRINKING_TROUGH, 2500, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void tirednessKeepsTheInstantOfItsFirstPoint() {
        Instant before = NOW.minusSeconds(60);
        MountGauges tired = gauges(0).withTiredness(5, before);

        assertThat(tired.using(item(BreedingItemKind.STROKER), 10, true, NOW))
                .isEqualTo(gauges(12).withTiredness(6, before));
    }

    @ParameterizedTest
    @CsvSource({"0, 100", "160, 100", "161, 115", "170, 115", "171, 130", "180, 130", "181, 150", "200, 150",
        "201, 180", "210, 180", "211, 210", "220, 210", "221, 250", "230, 250", "231, 300", "239, 300"})
    void aTiredMountLearnsFaster(int tiredness, int gain) {
        MountGauges trained = gauges(0).withTiredness(tiredness, NOW)
                .using(item(BreedingItemKind.LIGHTNING_THROWER), 100, true, NOW);

        assertThat(trained.stamina()).isEqualTo(100 + gain);
    }
}
