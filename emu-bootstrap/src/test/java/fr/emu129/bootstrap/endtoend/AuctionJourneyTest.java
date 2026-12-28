package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

/** Hôtel de vente des boulangers de Bonta, du paquet du client jusqu'à la base. */
class AuctionJourneyTest extends EndToEndTest {

    private static final int BAKERS_MAP = 2221;
    private static final int BAKERS_CLERK = 575;
    private static final int BREAD = 468;
    private static final int BREAD_TYPE = 33;

    private final JdbcTemplate save = database("test.db");

    @Test
    void aLotIsSoldBoughtAndPaidToTheBank() throws Exception {
        try (TestPlayer buyer = newPlayer("Clientpain", 8)) {
            String sellerId;
            try (TestPlayer seller = newPlayer("Boulanger", 8)) {
                sellerId = seller.id();
                String clerk = goToMarket(seller);
                goToMarket(buyer);
                seller.command("ITEM " + BREAD + " 20");
                long itemId = save.queryForObject("SELECT id FROM character_items WHERE character_id = ? "
                        + "AND template_id = ?", Long.class, sellerId, BREAD);

                seller.client().send("ER10|" + clerk);
                assertThat(readUntilPrefix(seller.client(), "ECK"))
                        .isEqualTo("ECK10|1,10,100;33,42;1;1000;20;" + clerk + ";320");
                assertThat(readUntilPrefix(seller.client(), "EL")).isEqualTo("EL");
                seller.client().send("EMO+" + itemId + "|2|1000");
                String added = readUntilPrefix(seller.client(), "EmK+");
                String listing = added.substring("EmK+".length()).split("\\|")[0];
                assertThat(added).startsWith("EmK+" + listing + "|10|" + BREAD + '|').contains("|1000|3");
                seller.client().send("EMO+" + itemId + "|2|2000");
                readUntilPrefix(seller.client(), "EmK+");
                seller.client().send("EHl" + BREAD, "EHP" + BREAD);
                assertThat(readUntilPrefix(seller.client(), "EHl")).as("the price is that of their own lot")
                        .endsWith(";;1000,1;");
                assertThat(readUntilPrefix(seller.client(), "EHP")).as("never sold").isEqualTo("EHP" + BREAD + "|-1");

                buyer.client().send("ER11|" + clerk, "EHT" + BREAD_TYPE);
                assertThat(readUntilPrefix(buyer.client(), "ECK")).startsWith("ECK11|1,10,100;33,42;");
                assertThat(readUntilPrefix(buyer.client(), "EHL")).isEqualTo("EHL33|" + BREAD);
                buyer.client().send("EHS33|" + BREAD);
                assertThat(readUntilPrefix(buyer.client(), "EHS")).isEqualTo("EHSK");
                String line = lineOf(readUntilPrefix(buyer.client(), "EHl"));

                buyer.client().send("EHB" + line + "|2|1000");
                assertThat(readUntilPrefix(buyer.client(), "EHm+")).startsWith("EHm+" + line + '|' + BREAD + '|')
                        .endsWith("||2000|");
                assertThat(readUntilPrefix(buyer.client(), "Im")).isEqualTo("Im068");
                assertThat(readUntilPrefix(seller.client(), "Im065"))
                        .isEqualTo("Im065;1000~" + BREAD + '~' + BREAD + "~10");
                assertThat(readUntilPrefix(seller.client(), "EmK-")).isEqualTo("EmK-" + listing);
                buyer.client().send("EHP" + BREAD);
                assertThat(readUntilPrefix(buyer.client(), "EHP")).isEqualTo("EHP" + BREAD + "|100");
            }
            awaitDeparture(buyer, sellerId);
            buyer.client().send("EHl" + BREAD);
            String line = lineOf(readUntilPrefix(buyer.client(), "EHl"));
            buyer.client().send("EHB" + line + "|2|2000");
            assertThat(readUntilPrefix(buyer.client(), "Im")).isEqualTo("Im068");

            assertThat(save.queryForObject("SELECT SUM(quantity) FROM character_items WHERE character_id = ? "
                    + "AND template_id = ?", Integer.class, buyer.id(), BREAD)).isEqualTo(20);
            assertThat(save.queryForObject("SELECT b.kamas FROM bank_kamas b JOIN characters c "
                    + "ON c.account_id = b.account_id WHERE c.id = ?", Long.class, sellerId)).isEqualTo(3000);
            assertThat(save.queryForObject("SELECT COUNT(*) FROM auction_listings", Integer.class)).isZero();

            try (FakeClient back = joinGameServer("boulanger")) {
                back.send("AS" + sellerId, "GC1");
                assertThat(readUntilPrefix(back, "Im073")).isEqualTo("Im073;2000~" + BREAD + '~' + BREAD + "~10");
            }
        }
    }

    /** Se rend à l'hôtel et renvoie le numéro d'acteur de son vendeur. */
    private static String goToMarket(TestPlayer player) throws Exception {
        player.command("TELEPORT " + BAKERS_MAP);
        player.client().send("GI");
        return Arrays.stream(readUntilPrefix(player.client(), "GM|+").split("\\|\\+"))
                .map(actor -> actor.split(";"))
                .filter(fields -> fields.length > 4 && fields[4].equals(String.valueOf(BAKERS_CLERK)))
                .findFirst().orElseThrow()[3];
    }

    private static void awaitDeparture(TestPlayer witness, String characterId) throws Exception {
        assertThat(readUntilPrefix(witness.client(), "GM|-")).isEqualTo("GM|-" + characterId);
    }

    private static String lineOf(String lineList) {
        return lineList.split("\\|")[1].split(";")[0];
    }
}
