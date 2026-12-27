package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import fr.emu129.protocol.codec.PathCodec;

/** Un objet posé au sol est vu de tous, et va à celui qui marche dessus. */
class GroundItemsJourneyTest extends EndToEndTest {

    private static final int BREAD = 468;
    /** Direction du client selon l'écart entre deux cellules voisines, sur une carte de 15 de large. */
    private static final Map<Integer, Character> DIRECTIONS = Map.of(1, 'a', 15, 'b', 14, 'd', -1, 'e', -15, 'f',
            -14, 'h');

    private final JdbcTemplate save = database("test.db");

    @Test
    void aDroppedItemGoesToWhoeverWalksOnIt() throws Exception {
        try (TestPlayer thrower = newPlayer("Semeur", 8); TestPlayer passerBy = newPlayer("Glaneur", 8)) {
            thrower.command("ITEM " + BREAD + " 5");
            long bread = save.queryForObject("SELECT id FROM character_items WHERE character_id = ? AND template_id = ?",
                    Long.class, thrower.id(), BREAD);

            thrower.client().send("OD" + bread + "|3");

            String shown = readUntilPrefix(passerBy.client(), "GDO+");
            assertThat(shown).endsWith(";" + BREAD + ";0");
            int cellId = Integer.parseInt(shown.substring("GDO+".length()).split(";")[0]);
            passerBy.client().send("GA001" + DIRECTIONS.get(cellId - TestPlayer.PLAYER_CELL)
                    + PathCodec.encodeCell(cellId));
            readUntilPrefix(passerBy.client(), "GA0;1;" + passerBy.id() + ';');
            passerBy.client().send("GKK0");

            assertThat(readUntilPrefix(thrower.client(), "GDO-")).isEqualTo("GDO-" + cellId);
            assertThat(readUntilPrefix(passerBy.client(), "OAKO")).contains("~" + Integer.toHexString(BREAD) + "~3~");
        }
    }
}
