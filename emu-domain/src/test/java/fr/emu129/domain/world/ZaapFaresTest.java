package fr.emu129.domain.world;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ZaapFaresTest {

    private static MapPlace place(int x, int y, String superArea) {
        return new MapPlace(new GameMap(1, "v", "", 15, 17, new MapCoordinates(x, y, 1), ""), "", "", superArea);
    }

    @Test
    void costsTenKamasPerMapInAStraightLine() {
        MapPlace astrub = place(4, -19, "Continent Amaknien");
        assertThat(new ZaapFares(10).between(astrub, astrub)).isZero();
        assertThat(new ZaapFares(10).between(astrub, place(-2, 0, "Continent Amaknien"))).isEqualTo(199);
        assertThat(ZaapFares.FREE.between(astrub, place(-2, 0, "Continent Amaknien"))).isZero();
    }

    @Test
    void costsAQuarterForBeginners() {
        assertThat(new ZaapFares(10).between(place(1, 3, "Zone de départ"), place(5, 0, "Zone de départ")))
                .isEqualTo(12);
    }
}
