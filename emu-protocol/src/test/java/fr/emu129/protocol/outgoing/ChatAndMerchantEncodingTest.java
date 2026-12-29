package fr.emu129.protocol.outgoing;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

/** Les messages de la discussion et du mode marchand, tels que les découpe le client 1.29. */
class ChatAndMerchantEncodingTest {

    private static final MerchantResponse.ShopItemView WHEAT = new MerchantResponse.ShopItemView(
            new ItemView(7, 289, 100, -1, List.of()), 15);
    private static final MerchantResponse.ShopItemView RING = new MerchantResponse.ShopItemView(
            new ItemView(8, 100, 1, -1, List.of()), 2500);

    @Test
    void channelsAreTurnedOnAndOff() {
        assertThat(new ChatResponse.ChannelsEnabled("*#$p").encode()).isEqualTo("cC+*#$p");
        assertThat(new ChatResponse.ChannelsDisabled("!").encode()).isEqualTo("cC-!");
    }

    @Test
    void aMessageGivesItsChannelItsSpeakerAndItsAttachments() {
        assertThat(new ChatResponse.ChatMessage("*", 7, "Alma", "Bonjour", "").encode())
                .isEqualTo("cMK*|7|Alma|Bonjour|");
        assertThat(new ChatResponse.ChatMessage("F", 7, "Alma", "Regarde", "289!1!").encode())
                .isEqualTo("cMKF|7|Alma|Regarde|289!1!");
        assertThat(new ChatResponse.RecipientOffline("Alma").encode()).isEqualTo("cMEfAlma");
    }

    @Test
    void aPlayerIsLocatedInOrOutOfAFight() {
        assertThat(new ChatResponse.PlayerLocated("Rawz", false, "Alma", 12).encode()).isEqualTo("BWKRawz|1|Alma|12");
        assertThat(new ChatResponse.PlayerLocated("Rawz", true, "Alma", 12).encode()).isEqualTo("BWKRawz|2|Alma|12");
        assertThat(new ChatResponse.PlayerNotLocated("Alma").encode()).isEqualTo("BWEAlma");
    }

    @Test
    void diceShowTheirChannelOnlyWhenTheyHaveOne() {
        assertThat(new ChatResponse.DiceRolled(7, "Alma", 2, 6, 9, "").encode()).isEqualTo("YdK|7|Alma|2|6|9");
        assertThat(new ChatResponse.DiceRolled(7, "Alma", 2, 6, 9, "PARTY").encode())
                .isEqualTo("YdK|7|Alma|2|6|9|PARTY");
        assertThat(new ChatResponse.DiceRefused("TOO_MANY_DICE", 10).encode()).isEqualTo("YdE|TOO_MANY_DICE|10");
    }

    @Test
    void serverTextsCarryTheirParametersWhenTheyHaveSome() {
        assertThat(new ChatResponse.InfoMessage("024", "").encode()).isEqualTo("Im024");
        assertThat(new ChatResponse.InfoMessage("021", "5~289").encode()).isEqualTo("Im021;5~289");
        assertThat(new ChatResponse.ServerDialog(16, "Alma").encode()).isEqualTo("M116|Alma|");
        assertThat(new ChatResponse.ClosingMessage(18, List.of("Alma", "stop ; merci|bien")).encode())
                .isEqualTo("M018|Alma;stop , merci/bien");
        assertThat(new ChatResponse.ServerNotice("Redémarrage", "FF0000").encode())
                .isEqualTo("cs<font color='#FF0000'>Redémarrage</font>");
    }

    @Test
    void theConsoleNeverReadsItsTextAsHtml() {
        assertThat(new ChatResponse.ConsoleMessage(2, "a < b & c > d").encode())
                .isEqualTo("BAT2a &lt; b &amp; c &gt; d");
        assertThat(new ChatResponse.ConsoleMessage(0, "ok").encode()).isEqualTo("BAT0ok");
    }

    @Test
    void theShopAndTheStandOpenTheirOwnWindow() {
        assertThat(new MerchantResponse.ShopOpened().encode()).isEqualTo("ECK6|");
        assertThat(new MerchantResponse.StandOpened(-71).encode()).isEqualTo("ECK4|-71");
        assertThat(new MerchantResponse.StandQuote(4000, 1, 4).encode()).isEqualTo("Eq4000|1|4");
    }

    @Test
    void theContentOfAShopListsEachItemWithItsPrice() {
        assertThat(new MerchantResponse.ShopContent(List.of(WHEAT, RING)).encode())
                .isEqualTo("EL7;100;289;;15|8;1;100;;2500");
        assertThat(new MerchantResponse.ShopContent(List.of()).encode()).isEqualTo("EL0;0;0;;0");
    }

    @Test
    void anItemOfTheShopChangesOrLeaves() {
        assertThat(new MerchantResponse.ShopItemChanged(WHEAT).encode()).isEqualTo("EiK+7|100|289||15");
        assertThat(new MerchantResponse.ShopItemRemoved(7).encode()).isEqualTo("EiK-7");
    }
}
