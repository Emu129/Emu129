package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

/** EMU129-135 : favoris et dépôt groupé dans le coffre de la banque, du paquet du client jusqu'à la base. */
class BankJourneyTest extends EndToEndTest {

    private static final int BANK_MAP = 7549;
    private static final int BANKER = 520;
    private static final int BANKER_QUESTION = 318;
    private static final int OPEN_BANK = 259;
    private static final int BREAD = 468;
    private static final int WHEAT = 289;
    private static final int HAT = 8243;

    private final JdbcTemplate save = database("test.db");

    @Test
    void aFavoriteStaysInTheBagWhenEverythingGoesToTheBank() throws Exception {
        try (TestPlayer player = newPlayer("Epargnant", 8)) {
            player.command("ITEM " + HAT).command("ITEM " + BREAD + " 3").command("ITEM " + WHEAT + " 7");
            long hat = itemOf(player, HAT);
            long bread = itemOf(player, BREAD);
            long wheat = itemOf(player, WHEAT);
            player.client().send("Ol" + hat + ",1");
            assertThat(readUntilPrefix(player.client(), "OCK")).as("the client reads the mark in the effects")
                    .contains(Integer.toHexString(2155) + '#');
            player.client().send("Od" + hat + "|1");
            assertThat(readUntilPrefix(player.client(), "Im")).isEqualTo("Im1900");

            openBank(player);
            player.client().send("ET1|" + hat + ',' + bread, "BD");
            player.readThrough("BD");
            assertThat(bagOf(player)).containsExactlyInAnyOrder(HAT, WHEAT);
            player.client().send("ET2|" + wheat, "BD");
            player.readThrough("BD");
            assertThat(bagOf(player)).as("no wheat in the bank yet").containsExactlyInAnyOrder(HAT, WHEAT);
            player.client().send("ET1|" + hat + ',' + wheat, "BD");
            assertThat(player.readThrough("BD")).anyMatch(message -> message.startsWith("EsKO+"));
            assertThat(bagOf(player)).containsExactly(HAT);
        }
    }

    private long itemOf(TestPlayer player, int templateId) {
        return save.queryForObject("SELECT id FROM character_items WHERE character_id = ? AND template_id = ?",
                Long.class, player.id(), templateId);
    }

    private List<Integer> bagOf(TestPlayer player) {
        return save.queryForList("SELECT template_id FROM character_items WHERE character_id = ?", Integer.class,
                player.id());
    }

    private static void openBank(TestPlayer player) throws Exception {
        player.command("TELEPORT " + BANK_MAP);
        player.client().send("GI");
        String banker = Arrays.stream(readUntilPrefix(player.client(), "GM|+").split("\\|\\+"))
                .map(actor -> actor.split(";"))
                .filter(fields -> fields.length > 4 && fields[4].equals(String.valueOf(BANKER)))
                .findFirst().orElseThrow()[3];
        player.client().send("DC" + banker);
        assertThat(readUntilPrefix(player.client(), "DQ")).startsWith("DQ" + BANKER_QUESTION);
        player.client().send("DR" + BANKER_QUESTION + '|' + OPEN_BANK);
        assertThat(readUntilPrefix(player.client(), "ECK")).startsWith("ECK5");
        readUntilPrefix(player.client(), "EL");
    }
}
