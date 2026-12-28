package fr.emu129.protocol.incoming;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.OptionalInt;
import java.util.OptionalLong;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Boutiques, objets utilisés, canaux, dés, titres, tenues et notes de contacts. */
class EverydayRequestsParserTest {

    private final GameMessageParser parser = new GameMessageParser();

    @Test
    void buyingAndSellingAtAShopGiveAnItemAndAQuantity() {
        assertThat(parser.parse("EB289|10")).isEqualTo(new GameRequest.ShopBuy(289, 10));
        assertThat(parser.parse("ES9000000000|3")).isEqualTo(new GameRequest.ShopSell(9_000_000_000L, 3));
    }

    @ParameterizedTest
    @ValueSource(strings = {"EB289", "EB289|10|1", "EBx|10", "EB289|x", "ES26", "ES26|3|1", "ESx|3", "ES26|x",
        "Yd2|6", "Ydx|6|*", "Yd2|x|*", "cC", "cC+", "cC*abc", "BaM4", "BaM4,5,6", "BaMx,5", "BaM4,x", "FNRawz",
        "FN|note", "ntx", "xE1|2", "xE1|2|a|b", "xEx|2|Nom", "xE1|x|Nom", "xSx", "xDx", "xLx", "OUx"})
    void aRequestThatDoesNotFollowItsFormatIsMalformed(String raw) {
        assertThat(parser.parse(raw)).isInstanceOf(ClientMessage.Malformed.class);
    }

    @Test
    void anItemIsUsedOnOneselfOnSomeoneOrOnACell() {
        assertThat(parser.parse("OU26")).isEqualTo(
                new GameRequest.ItemUse(26, OptionalLong.empty(), OptionalInt.empty(), 1));
        assertThat(parser.parse("OU26|7")).isEqualTo(
                new GameRequest.ItemUse(26, OptionalLong.of(7), OptionalInt.empty(), 1));
        assertThat(parser.parse("OU26|7|250")).isEqualTo(
                new GameRequest.ItemUse(26, OptionalLong.of(7), OptionalInt.of(250), 1));
        assertThat(parser.parse("OU26||250")).isEqualTo(
                new GameRequest.ItemUse(26, OptionalLong.empty(), OptionalInt.of(250), 1));
        assertThat(parser.parse("OU26|||5")).isEqualTo(
                new GameRequest.ItemUse(26, OptionalLong.empty(), OptionalInt.empty(), 5));
        assertThat(parser.parse("OU26|||x")).isEqualTo(
                new GameRequest.ItemUse(26, OptionalLong.empty(), OptionalInt.empty(), 1));
    }

    @Test
    void channelsAreTurnedOnOrOff() {
        assertThat(parser.parse("cC+*#")).isEqualTo(new GameRequest.ChannelSubscription(true, "*#"));
        assertThat(parser.parse("cC-!")).isEqualTo(new GameRequest.ChannelSubscription(false, "!"));
    }

    @Test
    void diceAreRolledInAChannelWhoseKeyMayHoldSeparators() {
        assertThat(parser.parse("Yd2|6|*")).isEqualTo(new GameRequest.DiceRollRequest(2, 6, "*"));
        assertThat(parser.parse("Yd2|6|")).isEqualTo(new GameRequest.DiceRollRequest(2, 6, ""));
        assertThat(parser.parse("Yd2|6|a|b")).isEqualTo(new GameRequest.DiceRollRequest(2, 6, "a|b"));
    }

    @Test
    void aGameMasterTeleportsFromTheWorldMap() {
        assertThat(parser.parse("BaM4,-19")).isEqualTo(new GameRequest.AdminWorldMapTeleport(4, -19));
        assertThat(parser.parse("BaX4,-19")).isEqualTo(new ClientMessage.Unknown("BaX4,-19"));
    }

    @Test
    void aNoteIsWrittenAboutAFriendOrAnEnemy() {
        assertThat(parser.parse("FNRawz|un ami")).isEqualTo(
                new GameRequest.ContactNoteChange(GameRequest.ContactListKind.FRIENDS, "Rawz", "un ami"));
        assertThat(parser.parse("iNRawz|")).isEqualTo(
                new GameRequest.ContactNoteChange(GameRequest.ContactListKind.ENEMIES, "Rawz", ""));
        assertThat(parser.parse("FNRawz|a|b")).isEqualTo(
                new GameRequest.ContactNoteChange(GameRequest.ContactListKind.FRIENDS, "Rawz", "a|b"));
    }

    @Test
    void aTitleIsChosenOrTakenOff() {
        assertThat(parser.parse("nt5")).isEqualTo(new GameRequest.TitleChoice(OptionalInt.of(5)));
        assertThat(parser.parse("nt 5 ")).isEqualTo(new GameRequest.TitleChoice(OptionalInt.of(5)));
        assertThat(parser.parse("nt1")).isEqualTo(new GameRequest.TitleChoice(OptionalInt.of(1)));
        assertThat(parser.parse("nt0")).isEqualTo(new GameRequest.TitleChoice(OptionalInt.empty()));
        assertThat(parser.parse("nt")).isEqualTo(new GameRequest.TitleChoice(OptionalInt.empty()));
        assertThat(parser.parse("nt ")).isEqualTo(new GameRequest.TitleChoice(OptionalInt.empty()));
    }

    @Test
    void equipmentSetsAreEditedSavedDeletedAndEquipped() {
        assertThat(parser.parse("xE2|5|Combat")).isEqualTo(new GameRequest.EquipmentSetEdition(2, 5, "Combat"));
        assertThat(parser.parse("xE2|5|")).isEqualTo(new GameRequest.EquipmentSetEdition(2, 5, ""));
        assertThat(parser.parse("xS2")).isEqualTo(new GameRequest.EquipmentSetSave(2));
        assertThat(parser.parse("xD2")).isEqualTo(new GameRequest.EquipmentSetDeletion(2));
        assertThat(parser.parse("xL2")).isEqualTo(new GameRequest.EquipmentSetEquip(2));
        assertThat(parser.parse("xG")).isEqualTo(new GameRequest.EquipmentSetList());
    }
}
