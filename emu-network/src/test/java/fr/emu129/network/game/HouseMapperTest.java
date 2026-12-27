package fr.emu129.network.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import fr.emu129.application.port.out.HouseEvent;
import fr.emu129.domain.bank.Bank;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.house.HouseSale;
import fr.emu129.domain.item.Inventory;
import fr.emu129.protocol.outgoing.ServerMessage;

/** Ce que le client 1.29.1 attend pour chaque nouvelle des maisons. */
class HouseMapperTest {

    private static final HouseEvent.ChestLock CHEST = new HouseEvent.ChestLock(new MapPosition(1524, 200), true);

    private static List<String> encode(HouseEvent event) {
        return HouseMapper.toMessages(event).stream().map(ServerMessage::encode).toList();
    }

    @Test
    void tellsWhoOwnsAHouse() {
        assertThat(encode(new HouseEvent.SignShown(68, Optional.empty(), true))).containsExactly("hP68|?;1");
        assertThat(encode(new HouseEvent.SignShown(68, Optional.of("Bob"), false))).containsExactly("hP68|Bob;0");
        assertThat(encode(new HouseEvent.HouseOwned(68, true, false))).containsExactly("hL+68;1;0;0");
        assertThat(encode(new HouseEvent.HouseLost(68))).containsExactly("hL-68");
    }

    @Test
    void tellsHowASaleGoes() {
        assertThat(encode(new HouseEvent.SaleWindowOpened(68, 100_000))).containsExactly("hCK68|100000");
        assertThat(encode(new HouseEvent.SaleWindowClosed())).containsExactly("hV");
        assertThat(encode(new HouseEvent.PriceSet(68, 5))).containsExactly("hSK68|5");
        assertThat(encode(new HouseEvent.PriceRefused(68, 5))).containsExactly("hSE68|5");
        assertThat(encode(new HouseEvent.HouseBought(68, 5))).containsExactly("hBK68|5");
        assertThat(encode(new HouseEvent.PriceChanged(7))).containsExactly("hBEC7");
        assertThat(encode(new HouseEvent.HouseLimitReached(1))).containsExactly("Im132;1");
        assertThat(encode(new HouseEvent.NotEnoughKamas())).containsExactly("Im182");
        assertThat(encode(new HouseEvent.HouseSold(new HouseSale(5, "Bob")))).containsExactly("M15|5;Bob|");
        assertThat(encode(new HouseEvent.NoLongerForSale())).singleElement().asString().contains("plus en vente");
    }

    @Test
    void tellsWhatIsLocked() {
        assertThat(encode(new HouseEvent.DoorLockChanged(68, true))).containsExactly("hX68|1");
        assertThat(encode(new HouseEvent.ChestLocksShown(List.of(CHEST,
                new HouseEvent.ChestLock(new MapPosition(1525, 201), false)))))
                .containsExactly("sL+1524_200;1|1525_201;0");
        assertThat(encode(new HouseEvent.ChestLockChanged(CHEST))).containsExactly("sX1524_200|1");
        assertThat(encode(new HouseEvent.CodeRequested(false))).containsExactly("KCK0|8");
        assertThat(encode(new HouseEvent.CodeRequested(true))).containsExactly("KCK1|8");
        assertThat(encode(new HouseEvent.CodeChanged())).containsExactly("KKK");
        assertThat(encode(new HouseEvent.WrongCode())).containsExactly("KKE");
        assertThat(encode(new HouseEvent.CodeWindowClosed())).containsExactly("KV");
    }

    @Test
    void opensAChestInTheWindowOfTheBank() {
        assertThat(encode(new HouseEvent.ChestOpened(new Bank(new Inventory(List.of()), new Kamas(30)))))
                .containsExactly("ECK5", "ELG30");
        assertThat(encode(new HouseEvent.ChestAbandoned())).singleElement().asString().contains("propriétaire");
        assertThat(encode(new HouseEvent.KickedOut("Bob"))).containsExactly("Im018;Bob");
        assertThat(encode(new HouseEvent.HouseRequired())).containsExactly("Im161");
    }
}
