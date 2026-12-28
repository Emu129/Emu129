package fr.emu129.protocol.outgoing;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

/** Les messages des maisons, de leurs coffres et de leurs codes, tels que les découpe le client 1.29. */
class HouseEncodingTest {

    private static final Optional<GuildBadge> GUILD = Optional.of(new GuildBadge("Les Bouftous", 9, 255, 36, 0));

    @Test
    void theSignOfADoorGivesItsOwnerAndShowsTheEmblemOnlyWhenShared() {
        assertThat(new HouseResponse.Sign(42, "Alma", true, Optional.empty()).encode()).isEqualTo("hP42|Alma;1");
        assertThat(new HouseResponse.Sign(42, HouseResponse.Sign.ABANDONED, false, Optional.empty()).encode())
                .isEqualTo("hP42|?;0");
        assertThat(new HouseResponse.Sign(42, "Alma", false, GUILD).encode())
                .isEqualTo("hP42|Alma;0;Les Bouftous;9,73,10,0");
    }

    @Test
    void theShareWithTheGuildEndsWithTheRightsGranted() {
        assertThat(new HouseResponse.GuildShare(42, Optional.empty(), 136).encode()).isEqualTo("hG42");
        assertThat(new HouseResponse.GuildShare(42, GUILD, 136).encode())
                .isEqualTo("hG42;Les Bouftous;9,73,10,0;136");
    }

    @Test
    void theOwnerFollowsHisHouseItsLockAndItsSale() {
        assertThat(new HouseResponse.Owned(42, true, false).encode()).isEqualTo("hL+42;1;0;0");
        assertThat(new HouseResponse.Owned(42, false, true).encode()).isEqualTo("hL+42;0;1;0");
        assertThat(new HouseResponse.Lost(42).encode()).isEqualTo("hL-42");
        assertThat(new HouseResponse.DoorLock(42, true).encode()).isEqualTo("hX42|1");
        assertThat(new HouseResponse.DoorLock(42, false).encode()).isEqualTo("hX42|0");
    }

    @Test
    void theSaleWindowOpensSetsAPriceAndCloses() {
        assertThat(new HouseResponse.SaleOpened(42, 150_000).encode()).isEqualTo("hCK42|150000");
        assertThat(new HouseResponse.SaleClosed().encode()).isEqualTo("hV");
        assertThat(new HouseResponse.PriceSet(true, 42, 150_000).encode()).isEqualTo("hSK42|150000");
        assertThat(new HouseResponse.PriceSet(false, 42, 150_000).encode()).isEqualTo("hSE42|150000");
        assertThat(new HouseResponse.Bought(42, 150_000).encode()).isEqualTo("hBK42|150000");
        assertThat(new HouseResponse.PriceChanged(160_000).encode()).isEqualTo("hBEC160000");
    }

    @Test
    void chestsAreNamedByTheirMapAndTheirCell() {
        HouseResponse.ChestView locked = new HouseResponse.ChestView(7411, 250, true);
        HouseResponse.ChestView open = new HouseResponse.ChestView(7412, 99, false);

        assertThat(new HouseResponse.ChestList(List.of(locked, open)).encode()).isEqualTo("sL+7411_250;1|7412_99;0");
        assertThat(new HouseResponse.ChestList(List.of()).encode()).isEqualTo("sL+");
        assertThat(new HouseResponse.ChestLock(locked).encode()).isEqualTo("sX7411_250|1");
        assertThat(new HouseResponse.ChestLock(open).encode()).isEqualTo("sX7412_99|0");
    }

    @Test
    void theCodeWindowAsksForACodeOrForANewOne() {
        assertThat(new HouseResponse.CodeRequest(false, 8).encode()).isEqualTo("KCK0|8");
        assertThat(new HouseResponse.CodeRequest(true, 8).encode()).isEqualTo("KCK1|8");
        assertThat(new HouseResponse.CodeResult(true).encode()).isEqualTo("KKK");
        assertThat(new HouseResponse.CodeResult(false).encode()).isEqualTo("KKE");
        assertThat(new HouseResponse.CodeClosed().encode()).isEqualTo("KV");
    }
}
