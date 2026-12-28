package fr.emu129.domain.world;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class MapCapabilitiesTest {

    @Test
    void aMapWithoutAnyBitForbidsNothing() {
        MapCapabilities none = MapCapabilities.NONE;

        assertThat(none.allowsChallenge()).isTrue();
        assertThat(none.allowsAggression()).isTrue();
        assertThat(none.allowsSavePoint()).isTrue();
        assertThat(none.allowsTeleport()).isTrue();
        assertThat(none.allowsPrism()).isTrue();
    }

    @Test
    void eachBitForbidsItsOwnActionOnly() {
        assertThat(allowed(new MapCapabilities(1))).containsExactly(false, true, true, true, true);
        assertThat(allowed(new MapCapabilities(2))).containsExactly(true, false, true, true, true);
        assertThat(allowed(new MapCapabilities(4))).containsExactly(true, true, false, true, true);
        assertThat(allowed(new MapCapabilities(8))).containsExactly(true, true, true, false, true);
        assertThat(allowed(new MapCapabilities(64))).containsExactly(true, true, true, true, false);
        assertThat(allowed(new MapCapabilities(16 + 32))).containsExactly(true, true, true, true, true);
        assertThat(allowed(new MapCapabilities(1 + 2 + 4 + 8 + 64))).containsExactly(false, false, false, false, false);
    }

    @Test
    void aNegativeValueIsRefused() {
        assertThatThrownBy(() -> new MapCapabilities(-1)).isInstanceOf(IllegalArgumentException.class);
    }

    private static boolean[] allowed(MapCapabilities map) {
        return new boolean[] {map.allowsChallenge(), map.allowsAggression(), map.allowsSavePoint(),
            map.allowsTeleport(), map.allowsPrism()};
    }
}
