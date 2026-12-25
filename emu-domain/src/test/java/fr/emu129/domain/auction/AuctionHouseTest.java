package fr.emu129.domain.auction;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.Set;

import org.junit.jupiter.api.Test;

class AuctionHouseTest {

    @Test
    void theTaxIsTheOneTheClientShows() {
        AuctionHouse house = house(5);
        assertThat(house.taxOn(1)).as("at least one kama").isEqualTo(1);
        assertThat(house.taxOn(109)).isEqualTo(5);
        assertThat(house.taxOn(110)).as("rounded half up").isEqualTo(6);
        assertThat(house.taxOn(1_000_000_000)).isEqualTo(50_000_000);
        assertThat(house(0).taxOn(1_000)).isZero();
    }

    @Test
    void lotsAreNumberedFromOne() {
        assertThat(LotSize.ofRank(0)).isEmpty();
        assertThat(LotSize.ofRank(1)).contains(LotSize.ONE);
        assertThat(LotSize.ofRank(3)).contains(LotSize.HUNDRED);
        assertThat(LotSize.ofRank(4)).isEmpty();
        assertThat(LotSize.ofQuantity(10)).isEqualTo(LotSize.TEN);
    }

    private static AuctionHouse house(int tax) {
        return new AuctionHouse(1, 1, Set.of(), tax, 50, 5, Duration.ofHours(72));
    }
}
