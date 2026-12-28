package fr.emu129.domain.conquest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.MapPosition;

class TerritoriesTest {

    private static final Village VILLAGE = new Village(50,
            new VillageHeart(new MapPosition(500, 1), 5001, 5002), 501, Set.of(),
            new MapPosition(502, 2), Alignment.BONTA);
    private static final Village OTHER_VILLAGE = new Village(40,
            new VillageHeart(new MapPosition(400, 1), 4001, 4002), 401, Set.of(),
            new MapPosition(402, 2), Alignment.BRAKMAR);
    /**
     * Sous-zones 10 et 20 à conquérir (zone 1), village 50 et sa dépendance 51 (zone 2), village 40 (zone 3),
     * 70 dans Bonta (zone 7), 110 dans Brâkmar (zone 11), 90 qui ne dépend de rien (zone 9).
     */
    private static final Territories TERRITORIES = new Territories(
            Map.of(10, 1, 20, 1, 50, 2, 51, 2, 40, 3, 70, 7, 110, 11, 90, 9),
            Map.of(20, Set.of(10), 10, Set.of(20, 50), 50, Set.of(10), 40, Set.of()),
            List.of(VILLAGE, OTHER_VILLAGE), Map.of(1000, 2000));

    @Test
    void territoriesAndVillagesComeInAStableOrder() {
        assertThat(TERRITORIES.all()).containsExactly(10, 20, 40, 50);
        assertThat(TERRITORIES.villages()).containsExactly(OTHER_VILLAGE, VILLAGE);
        assertThat(TERRITORIES.village(50)).contains(VILLAGE);
        assertThat(TERRITORIES.village(10)).isEmpty();
    }

    @Test
    void aTerritoryKnowsItsNeighboursAndASubAreaItsArea() {
        assertThat(TERRITORIES.neighboursOf(10)).containsExactlyInAnyOrder(20, 50);
        assertThat(TERRITORIES.neighboursOf(90)).isEmpty();
        assertThat(TERRITORIES.areaOf(51)).isEqualTo(2);
        assertThat(TERRITORIES.areaOf(999)).isEqualTo(-1);
    }

    @Test
    void aSubAreaDependsOnItselfOrOnTheVillageOfItsArea() {
        assertThat(TERRITORIES.territoryOf(10)).contains(10);
        assertThat(TERRITORIES.territoryOf(51)).contains(50);
        assertThat(TERRITORIES.territoryOf(90)).isEmpty();
        assertThat(TERRITORIES.territoryOf(999)).isEmpty();
    }

    @Test
    void aTerritoryGovernsItselfAndWhatDependsOnIt() {
        assertThat(TERRITORIES.governedBy(50)).containsExactly(50, 51);
        assertThat(TERRITORIES.governedBy(10)).containsExactly(10);
        assertThat(TERRITORIES.governedBy(90)).isEmpty();
    }

    @Test
    void theCitiesKeepTheirSideForEver() {
        assertThat(TERRITORIES.cityOf(70)).contains(Alignment.BONTA);
        assertThat(TERRITORIES.cityOf(110)).contains(Alignment.BRAKMAR);
        assertThat(TERRITORIES.cityOf(10)).isEmpty();
        assertThat(TERRITORIES.cityOf(999)).isEmpty();
    }

    @Test
    void everySubAreaOfACityOrOfATerritoryHasASideEvenNeutral() {
        assertThat(TERRITORIES.alignedSubAreas()).containsExactly(10, 20, 40, 50, 51, 70, 110);
    }

    @Test
    void aVillageAlwaysBelongsToACity() {
        MapPosition somewhere = new MapPosition(500, 1);
        assertThatThrownBy(() -> new Village(50, new VillageHeart(somewhere, 1, 2), 501, Set.of(), somewhere,
                Alignment.NEUTRAL))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aVillageGuardServesTheSideThatHoldsTheVillage() {
        assertThat(TERRITORIES.isGuard(1000)).isTrue();
        assertThat(TERRITORIES.isGuard(2000)).isTrue();
        assertThat(TERRITORIES.isGuard(3000)).isFalse();
        assertThat(TERRITORIES.isGuard(5001)).as("its heart too").isTrue();
        assertThat(TERRITORIES.guardOf(5001, Alignment.BRAKMAR)).isEqualTo(VILLAGE.heart().monsterOf(Alignment.BRAKMAR));
        assertThat(TERRITORIES.guardOf(5002, Alignment.BONTA)).isEqualTo(VILLAGE.heart().monsterOf(Alignment.BONTA));
        assertThat(TERRITORIES.guardOf(1000, Alignment.BRAKMAR)).isEqualTo(2000);
        assertThat(TERRITORIES.guardOf(2000, Alignment.BRAKMAR)).isEqualTo(2000);
        assertThat(TERRITORIES.guardOf(2000, Alignment.BONTA)).isEqualTo(1000);
        assertThat(TERRITORIES.guardOf(1000, Alignment.BONTA)).isEqualTo(1000);
        assertThat(TERRITORIES.guardOf(1000, Alignment.NEUTRAL)).isEqualTo(1000);
        assertThat(TERRITORIES.guardOf(2000, Alignment.MERCENARY)).isEqualTo(2000);
        assertThat(TERRITORIES.guardOf(3000, Alignment.BRAKMAR)).isEqualTo(3000);
        assertThat(TERRITORIES.guardOf(3000, Alignment.BONTA)).isEqualTo(3000);
    }
}
