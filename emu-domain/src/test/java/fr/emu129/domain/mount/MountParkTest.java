package fr.emu129.domain.mount;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.character.CharacterId;

class MountParkTest {

    private static final BreedingItem MANGER = new BreedingItem(7606, BreedingItemKind.MANGER, 1000);
    private static final CharacterId OWNER = new CharacterId(7);

    @Test
    void aParkWithoutPriceIsPublic() {
        MountPark park = new MountPark(8747, 100, 5, 200, Map.of(150, MANGER));

        assertThat(park.price()).isZero();
        assertThat(park.isPublic()).isTrue();
        assertThat(park.maxLaidObjects()).isEqualTo(5);
        assertThat(new MountPark(8747, 100, 5, 200, 1, Map.of()).isPublic()).isFalse();
    }

    @Test
    void aParkStandsOnARealMapAndItsNumbersAreNeverNegative() {
        assertThat(new MountPark(1, 0, 0, 0, 0, Map.of()).mapId()).isEqualTo(1);
        assertThatThrownBy(() -> new MountPark(0, 0, 0, 0, 0, Map.of())).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new MountPark(1, -1, 0, 0, 0, Map.of())).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new MountPark(1, 0, -1, 0, 0, Map.of())).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new MountPark(1, 0, 0, -1, 0, Map.of())).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new MountPark(1, 0, 0, 0, -1, Map.of())).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aFixtureOfTheCityBelongsToNobodyAndNeverWearsOut() {
        LaidObject fixture = LaidObject.fixture(150, MANGER);

        assertThat(fixture).isEqualTo(new LaidObject(150, MANGER, Optional.empty(), 1000));
        assertThat(fixture.belongsTo(OWNER)).isFalse();
        assertThat(fixture.used()).isSameAs(fixture);
        assertThat(fixture.broken()).isFalse();
    }

    @Test
    void anObjectLaidByAPlayerLosesOnePointByUseUntilItBreaks() {
        LaidObject laid = new LaidObject(150, MANGER, Optional.of(OWNER), 2);

        assertThat(laid.belongsTo(OWNER)).isTrue();
        assertThat(laid.belongsTo(new CharacterId(8))).isFalse();
        assertThat(laid.used()).isEqualTo(new LaidObject(150, MANGER, Optional.of(OWNER), 1));
        assertThat(laid.used().broken()).isFalse();
        assertThat(laid.used().used().broken()).isTrue();
        assertThat(laid.used().used().used().durability()).isZero();
    }

    @Test
    void aLaidObjectStandsOnACellAndItsDurabilityIsNeverNegative() {
        assertThat(new LaidObject(0, MANGER, Optional.empty(), 0).broken()).isTrue();
        assertThatThrownBy(() -> new LaidObject(-1, MANGER, Optional.empty(), 1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new LaidObject(0, MANGER, Optional.empty(), -1))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
