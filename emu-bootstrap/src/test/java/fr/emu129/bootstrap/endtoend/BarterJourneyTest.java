package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

/** Chaque troc des PNJ du monde, fait par un faux client : il pose le prix, voit ce qu'on lui propose et valide. */
class BarterJourneyTest extends EndToEndTest {

    private static final int IOP = 8;
    private static final int CELL = 200;

    private final JdbcTemplate save = database("test.db");

    @Test
    void everyNpcGivesWhatItPromises() throws Exception {
        JdbcTemplate world = database("world.db");
        List<Map<String, Object>> barters = world.queryForList("""
                SELECT b.npc_template_id AS npc, b.position, b.item_template_id AS item, b.quantity,
                       (SELECT MIN(p.map_id) FROM npc_placements p WHERE p.template_id = b.npc_template_id) AS map
                FROM npc_barters b WHERE b.npc_template_id IN (SELECT template_id FROM npc_placements)
                ORDER BY b.npc_template_id, b.position""");
        assertThat(barters).hasSizeGreaterThan(100);
        try (TestPlayer player = newPlayer("Troqueur", IOP)) {
            int npc = 0;
            String actor = "";
            for (Map<String, Object> barter : barters) {
                if (npc != number(barter, "npc")) {
                    npc = number(barter, "npc");
                    actor = QuestPlaythroughTest.actorOf(npc,
                            QuestPlaythroughTest.goTo(player, number(barter, "map"), CELL));
                }
                List<Map<String, Object>> price = world.queryForList("""
                        SELECT item_template_id AS item, quantity FROM npc_barter_costs
                        WHERE npc_template_id = ? AND position = ?""", npc, barter.get("position"));
                barter(player, actor, barter, price);
            }
        }
    }

    private void barter(TestPlayer player, String npc, Map<String, Object> barter, List<Map<String, Object>> price)
            throws Exception {
        save.update("DELETE FROM character_items WHERE character_id = ?", Long.valueOf(player.id()));
        for (Map<String, Object> asked : price) {
            player.command("ITEM " + asked.get("item") + ' ' + asked.get("quantity"));
        }
        // Un certificat de dragodinde s'échange par « Échanger une monture ».
        player.client().send((number(barter, "npc") == 913 ? "ER18|" : "ER2|") + npc);
        assertThat(readUntilPrefix(player.client(), "E")).isEqualTo("ECK2|" + npc);
        for (Map<String, Object> asked : price) {
            for (Map<String, Object> stack : save.queryForList(
                    "SELECT id, quantity FROM character_items WHERE character_id = ? AND template_id = ?",
                    Long.valueOf(player.id()), asked.get("item"))) {
                player.client().send("EMO+" + stack.get("id") + '|' + stack.get("quantity"));
            }
        }
        assertThat(readUntilPrefix(player.client(), "EmKO+")).as("barter " + barter)
                .startsWith("EmKO+" + barter.get("item") + '|' + barter.get("quantity") + '|' + barter.get("item"));
        assertThat(readUntilPrefix(player.client(), "EK")).isEqualTo("EK1" + npc);
        player.client().send("EK");
        assertThat(readUntilPrefix(player.client(), "EV")).isEqualTo("EVa");
        assertThat(save.queryForList("SELECT template_id FROM character_items WHERE character_id = ?", Integer.class,
                Long.valueOf(player.id()))).containsOnly(number(barter, "item"));
    }

    private static int number(Map<String, Object> row, String column) {
        return ((Number) row.get(column)).intValue();
    }
}
