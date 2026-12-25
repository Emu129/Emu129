package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

/** Mode marchand, du magasin garni au retour du joueur. */
class MerchantJourneyTest extends EndToEndTest {

    private static final int MARKET_MAP = 2221;
    private static final int BREAD = 468;
    private static final String MERCHANT_TYPE = "-5";

    private final JdbcTemplate save = database("test.db");

    @Test
    void aDisconnectedMerchantKeepsSelling() throws Exception {
        try (TestPlayer buyer = newPlayer("Chalande", 8)) {
            TestPlayer seller = newPlayer("Camelot", 8);
            String sellerId = seller.id();
            // Le serveur ferme lui-même la connexion d'un joueur qui devient marchand.
            try (FakeClient connection = seller.client()) {
                seller.command("TELEPORT " + MARKET_MAP + " 383").command("ITEM " + BREAD + " 20");
                buyer.command("TELEPORT " + MARKET_MAP);
                long itemId = save.queryForObject("SELECT id FROM character_items WHERE character_id = ? "
                        + "AND template_id = ?", Long.class, sellerId, BREAD);

                connection.send("Eq");
                assertThat(readUntilPrefix(connection, "Im")).isEqualTo("Im123");
                connection.send("ER6|");
                assertThat(readUntilPrefix(connection, "ECK")).isEqualTo("ECK6|");
                assertThat(readUntilPrefix(connection, "EiK")).isEqualTo("EiK-0");
                connection.send("EMO+" + itemId + "|20|100");
                assertThat(readUntilPrefix(connection, "EiK")).startsWith("EiK+").contains("|20|" + BREAD + '|')
                        .endsWith("|100");
                connection.send("Eq");
                assertThat(readUntilPrefix(connection, "Eq")).isEqualTo("Eq2000|1|2");
                connection.send("EQ");
                String[] merchant = awaitMerchant(buyer, sellerId);
                assertThat(merchant[4]).isEqualTo("Camelot");
            }

            buyer.client().send("ER4|" + sellerId + "|311");
            assertThat(readUntilPrefix(buyer.client(), "ECK")).isEqualTo("ECK4|" + sellerId);
            String shop = readUntilPrefix(buyer.client(), "EL");
            assertThat(shop).contains(";20;" + BREAD + ';').endsWith(";100");
            String shopItem = shop.substring("EL".length()).split(";")[0];
            buyer.client().send("EB" + shopItem + "|5");
            assertThat(readUntilPrefix(buyer.client(), "EB")).isEqualTo("EBK");

            try (FakeClient back = joinGameServer("camelot")) {
                back.send("AS" + sellerId, "GC1");
                assertThat(readUntilPrefix(back, "Im045")).isEqualTo("Im045;500");
                assertThat(readUntilPrefix(buyer.client(), "EV")).isEqualTo("EV");
                assertThat(readUntilPrefix(buyer.client(), "GM|-")).isEqualTo("GM|-" + sellerId);
                back.send("ER6|");
                assertThat(readUntilPrefix(back, "EL")).contains(";15;" + BREAD + ';');
            }
            assertThat(save.queryForObject("SELECT SUM(quantity) FROM character_items WHERE character_id = ? "
                    + "AND template_id = ?", Integer.class, buyer.id(), BREAD)).isEqualTo(5);
            assertThat(save.queryForObject("SELECT COUNT(*) FROM merchant_stands", Integer.class)).isZero();
        }
    }

    /** Lit les acteurs qui apparaissent jusqu'au marchand attendu. */
    private static String[] awaitMerchant(TestPlayer witness, String merchantId) throws Exception {
        while (true) {
            Optional<String[]> merchant = Arrays.stream(readUntilPrefix(witness.client(), "GM|+").split("\\|\\+"))
                    .map(actor -> actor.split(";"))
                    .filter(fields -> fields.length > 5 && fields[3].equals(merchantId)
                            && fields[5].equals(MERCHANT_TYPE))
                    .findFirst();
            if (merchant.isPresent()) {
                return merchant.get();
            }
        }
    }
}
