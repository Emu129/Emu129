package fr.emu129.domain.world;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.OptionalInt;

import org.junit.jupiter.api.Test;

class AppearanceAndMapPlaceTest {

    private static final GameMap MAP = new GameMap(1, "v", "", 15, 17, MapCoordinates.UNKNOWN, "");

    @Test
    void theScaleGoesFromTenToFiveHundredPercent() {
        assertThat(Appearance.NORMAL).isEqualTo(new Appearance(OptionalInt.empty(), 100));
        assertThat(Appearance.NORMAL.scaledTo(10).scale()).isEqualTo(10);
        assertThat(Appearance.NORMAL.scaledTo(500).scale()).isEqualTo(500);
        assertThatThrownBy(() -> Appearance.NORMAL.scaledTo(9)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Appearance.NORMAL.scaledTo(501)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aMorphIsARealLookAndKeepsTheScale() {
        assertThat(Appearance.NORMAL.scaledTo(150).morphedInto(1)).isEqualTo(new Appearance(OptionalInt.of(1), 150));
        assertThat(Appearance.NORMAL.morphedInto(9001).scaledTo(50)).isEqualTo(new Appearance(OptionalInt.of(9001), 50));
        assertThatThrownBy(() -> Appearance.NORMAL.morphedInto(0)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aPlaceIsFoundByAnyOfItsZonesWithoutAccentsNorCapitals() {
        MapPlace place = new MapPlace(MAP, "//Forêt des Abraknydes", "Amakna", "Continent Amaknien");

        assertThat(place.isIn("foret")).isTrue();
        assertThat(place.isIn("  AMAKNA ")).isTrue();
        assertThat(place.isIn("continent")).isTrue();
        assertThat(place.isIn("bonta")).isFalse();
        assertThat(place.isIn(" ")).isFalse();
        assertThat(new MapPlace(MAP, "Port", "Sufokia", "Monde").isIn("port")).isTrue();
        assertThat(new MapPlace(MAP, "Port", "Sufokia", "Monde").isIn("sufokia")).isTrue();
        assertThat(new MapPlace(MAP, "Port", "Sufokia", "Monde").isIn("monde")).isTrue();
    }

    @Test
    void beginnersStartInIncarnam() {
        assertThat(new MapPlace(MAP, "Champs", "Incarnam", "Zone de départ").inBeginnerArea()).isTrue();
        assertThat(new MapPlace(MAP, "Port", "Amakna", "Continent Amaknien").inBeginnerArea()).isFalse();
    }

    @Test
    void theLabelGivesTheAreaThenTheSubAreaUnlessTheyAreTheSame() {
        assertThat(new MapPlace(MAP, "//Forêt des Abraknydes", "Amakna", "Monde").label())
                .isEqualTo("Amakna, Forêt des Abraknydes");
        assertThat(new MapPlace(MAP, "Port", "Sufokia", "Monde").label()).isEqualTo("Sufokia, Port");
        assertThat(new MapPlace(MAP, "astrub", "Astrub", "Monde").label()).isEqualTo("Astrub");
        assertThat(new MapPlace(MAP, "//Astrub", "Astrub", "Monde").label()).isEqualTo("Astrub");
    }
}
