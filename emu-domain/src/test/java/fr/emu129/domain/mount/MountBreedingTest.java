package fr.emu129.domain.mount;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.Orientation;

/** Ce que les objets d'élevage, le repos, les repas et les chevauchées font aux jauges d'une dragodinde. */
class MountBreedingTest {

    private static final Instant NOW = Instant.parse("2026-12-14T12:00:00Z");
    private static final MountModel INDIGO = new MountModel(17, "Dragodinde Indigo", 7816, List.of(), 3, 3_000);

    private static Mount mount(Gender gender, MountGauges gauges) {
        return new Mount(new MountId(1), new CharacterId(1), INDIGO, Mount.DEFAULT_NAME, gender, 1, 0,
                MountPlace.EQUIPPED, OptionalInt.empty(), false, false).with(gauges);
    }

    private static MountGauges gauges(int serenity, int tiredness) {
        return new MountGauges(100, 500, 0, 0, serenity, tiredness, NOW);
    }

    private static BreedingItem item(BreedingItemKind kind) {
        return new BreedingItem(1, kind, 1_500);
    }

    private static MountGauges after(Gender gender, MountGauges before, BreedingItemKind kind) {
        return mount(gender, before).using(item(kind), NOW).orElseThrow().gauges();
    }

    @Test
    void eachItemTrainsItsOwnGaugeAndTires() {
        assertThat(after(Gender.MALE, gauges(0, 0), BreedingItemKind.SLAPPER))
                .isEqualTo(new MountGauges(100, 500, 0, 0, -17, 1, NOW));
        assertThat(after(Gender.FEMALE, gauges(0, 0), BreedingItemKind.STROKER))
                .isEqualTo(new MountGauges(100, 500, 0, 0, 17, 1, NOW));
        assertThat(after(Gender.MALE, gauges(-50, 0), BreedingItemKind.LIGHTNING_THROWER).stamina()).isEqualTo(15);
        assertThat(after(Gender.MALE, gauges(50, 0), BreedingItemKind.DRAGOBUTT).love()).isEqualTo(15);
        assertThat(after(Gender.MALE, gauges(50, 0), BreedingItemKind.DRINKING_TROUGH).maturity()).isEqualTo(503);
        assertThat(after(Gender.MALE, gauges(50, 7), BreedingItemKind.MANGER)).as("eating does not tire")
                .isEqualTo(new MountGauges(103, 500, 0, 0, 48, 7, NOW));
    }

    @Test
    void anItemNeedsTheRightMood() {
        assertThat(mount(Gender.MALE, gauges(1, 0)).using(item(BreedingItemKind.LIGHTNING_THROWER), NOW)).isEmpty();
        assertThat(mount(Gender.MALE, gauges(-1, 0)).using(item(BreedingItemKind.DRAGOBUTT), NOW)).isEmpty();
        assertThat(mount(Gender.MALE, gauges(2_001, 0)).using(item(BreedingItemKind.DRINKING_TROUGH), NOW)).isEmpty();
        assertThat(mount(Gender.MALE, MountGauges.ADULT).using(item(BreedingItemKind.DRINKING_TROUGH), NOW))
                .as("an adult no longer grows").isEmpty();
        assertThat(mount(Gender.MALE, gauges(0, 240)).using(item(BreedingItemKind.STROKER), NOW))
                .as("an exhausted mount does nothing").isEmpty();
    }

    @Test
    void aTiredMountLearnsFaster() {
        assertThat(after(Gender.MALE, gauges(-50, 165), BreedingItemKind.LIGHTNING_THROWER).stamina()).isEqualTo(17);
        assertThat(after(Gender.MALE, gauges(-50, 235), BreedingItemKind.LIGHTNING_THROWER).stamina()).isEqualTo(45);
    }

    @Test
    void tirednessFadesByTenPointsAnHour() {
        MountGauges tired = gauges(0, 100);
        assertThat(tired.restedAt(NOW.plus(Duration.ofMinutes(5)))).isEqualTo(tired);
        MountGauges rested = tired.restedAt(NOW.plus(Duration.ofMinutes(63)));
        assertThat(rested.tiredness()).isEqualTo(90);
        assertThat(rested.restedAt(NOW.plus(Duration.ofMinutes(66))).tiredness()).as("no minute is lost").isEqualTo(89);
        assertThat(tired.restedAt(NOW.plus(Duration.ofDays(2))).tiredness()).isZero();
    }

    @Test
    void itGrowsUpBeforeCarryingARider() {
        Mount young = mount(Gender.MALE, MountGauges.ADULT.withMaturity(1_000));
        assertThat(young.size()).isEqualTo(50);
        assertThat(young.with(young.gauges().withMaturity(1_500)).size()).isEqualTo(75);
        assertThat(young.mountable()).isFalse();
        Mount adult = young.with(young.gauges().withMaturity(3_000));
        assertThat(adult.size()).isEqualTo(100);
        assertThat(adult.mountable()).isTrue();
        assertThat(adult.with(adult.gauges().withEnergy(1)).afterOneMap().mountable()).as("no energy left").isFalse();
        assertThat(adult.with(adult.gauges().withTiredness(240, NOW)).mountable()).isFalse();
    }

    @Test
    void mealsRestoreEnergyUpToTheMaximumOfItsGeneration() {
        Mount hungry = mount(Gender.MALE, MountGauges.ADULT.withEnergy(1_195));
        assertThat(hungry.maxEnergy()).isEqualTo(1_220);
        assertThat(MountFood.neededBy(hungry)).isEqualTo(3);
        assertThat(hungry.fed(30).gauges().energy()).isEqualTo(1_220);
    }

    @Test
    void aWalkStopsAtTheFenceAtAnotherMountAndInFrontOfAnItem() {
        // Tout est du sol d'enclos, sauf la moitié basse de la carte.
        MapLayout layout = MapLayout.of(new GameMap(1, "v", "", 15, 17, MapCoordinates.UNKNOWN,
                "HhOaeaaaaa".repeat(240) + "HhGaeaaaaa".repeat(239)));

        PaddockWalk free = PaddockWalk.of(layout, 91, Orientation.SOUTH_EAST, 3, Set.of(), Set.of());
        assertThat(free.cellId()).isEqualTo(136);
        assertThat(free.path().orElseThrow().destination()).isEqualTo(136);
        assertThat(PaddockWalk.of(layout, 91, Orientation.SOUTH_EAST, 3, Set.of(), Set.of(121)).cellId())
                .isEqualTo(106);
        PaddockWalk stopped = PaddockWalk.of(layout, 91, Orientation.SOUTH_EAST, 3, Set.of(121), Set.of());
        assertThat(stopped.cellId()).isEqualTo(106);
        assertThat(stopped.object()).hasValue(121);
        assertThat(PaddockWalk.of(layout, 230, Orientation.SOUTH_EAST, 3, Set.of(), Set.of()).path())
                .as("the fence").isEmpty();

        assertThat(PaddockWalk.towards(layout, 91, 136)).isEqualTo(Orientation.SOUTH_EAST);
        assertThat(PaddockWalk.awayFrom(layout, 91, 136)).isEqualTo(Orientation.NORTH_WEST);
    }
}
