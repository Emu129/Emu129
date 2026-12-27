package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

/** N'importe qui brise ses équipements en runes au concasseur de Munster, sans métier ni outil. */
class CrusherJourneyTest extends EndToEndTest {

    /** Atelier de forgemages : son concasseur est sur la cellule 241. */
    private static final int WORKSHOP = 8731;
    private static final int CRUSHER_CELL = 241;
    private static final int CRUSH = 181;
    private static final int DAGGERS = 211;
    private static final int ASH = 303;

    private final JdbcTemplate save = database("test.db");

    @Test
    void equipmentIsBrokenIntoRunes() throws Exception {
        try (TestPlayer player = newPlayer("Briseur", 8)) {
            player.command("ITEM " + DAGGERS + " 40").command("ITEM " + ASH + " 1")
                    .command("TELEPORT " + WORKSHOP + " 255");
            player.client().send("GI");
            readUntilPrefix(player.client(), "GDK");

            player.client().send("GA500" + CRUSHER_CELL + ';' + CRUSH);
            assertThat(readUntilPrefix(player.client(), "ECK")).isEqualTo("ECK3|50;" + CRUSH);
            player.client().send("EMO+" + itemOf(player, ASH) + "|1+" + itemOf(player, DAGGERS) + "|40", "EK");

            assertThat(readUntilPrefix(player.client(), "EmKO+")).isNotEmpty();
            assertThat(countOf(player, DAGGERS)).isZero();
            assertThat(countOf(player, ASH)).as("only equipment is broken").isEqualTo(1);
            player.client().send("EV");
            assertThat(readUntilPrefix(player.client(), "EV")).isEqualTo("EV");
        }
    }

    private long itemOf(TestPlayer owner, int templateId) {
        return save.queryForObject("SELECT id FROM character_items WHERE character_id = ? AND template_id = ?",
                Long.class, owner.id(), templateId);
    }

    private int countOf(TestPlayer owner, int templateId) {
        return save.queryForObject("SELECT COALESCE(SUM(quantity), 0) FROM character_items WHERE character_id = ? "
                + "AND template_id = ?", Integer.class, owner.id(), templateId);
    }
}
