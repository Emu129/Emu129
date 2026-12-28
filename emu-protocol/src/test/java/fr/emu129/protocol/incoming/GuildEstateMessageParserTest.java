package fr.emu129.protocol.incoming;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Ce que le client envoie des enclos et des maisons de guilde. */
class GuildEstateMessageParserTest {

    private final GameMessageParser parser = new GameMessageParser();

    @Test
    void readsMountParkSales() {
        assertThat(parser.parse("Rb1175000")).isEqualTo(new GameRequest.MountRequest.ParkPurchase(1_175_000));
        assertThat(parser.parse("Rs0")).isEqualTo(new GameRequest.MountRequest.ParkPriceChange(0));
        assertThat(parser.parse("Rv")).isEqualTo(new GameRequest.MountRequest.ParkSaleClose());
        assertThat(parser.parse("Ro320")).isEqualTo(new GameRequest.MountRequest.LaidObjectRemoval(320));
    }

    @Test
    void readsWhatAHouseShares() {
        assertThat(parser.parse("hG")).isEqualTo(new GameRequest.HouseRequest.ShareQuery());
        assertThat(parser.parse("hG+")).isEqualTo(new GameRequest.HouseRequest.Sharing(true));
        assertThat(parser.parse("hG-")).isEqualTo(new GameRequest.HouseRequest.Sharing(false));
        assertThat(parser.parse("hG138")).isEqualTo(new GameRequest.HouseRequest.ShareRights(138));
    }

    @Test
    void readsTravelsFromTheGuildWindow() {
        assertThat(parser.parse("gf8743")).isEqualTo(new GameRequest.GuildTravelRequest.ToMountPark(8743));
        assertThat(parser.parse("gh68")).isEqualTo(new GameRequest.GuildTravelRequest.ToHouse(68));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Rb", "Rbx", "Rs", "Ro", "Rox", "hGx", "gf", "ghx"})
    void refusesWhatIsNotANumber(String raw) {
        assertThat(parser.parse(raw)).isInstanceOf(ClientMessage.Malformed.class);
    }
}
