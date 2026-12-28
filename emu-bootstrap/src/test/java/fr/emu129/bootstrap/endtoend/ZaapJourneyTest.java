package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

/** EMU129-141 : la liste des zaaps marque le zaap de sauvegarde, que l'on change depuis la liste. */
class ZaapJourneyTest extends EndToEndTest {

    private static final int ASTRUB = 7411;
    private static final int USE_SKILL = 114;
    /** Donnés par le plugin start-boost. */
    private static final int START_KAMAS = 1_000_000;
    /** N'importe quelle case : le serveur ne regarde que la carte. */
    private static final String OPEN_LIST = "GA500268;" + USE_SKILL;

    private final JdbcTemplate world = database("world.db");

    @Test
    void theZaapListSavesThePlayerWhereItStands() throws Exception {
        try (TestPlayer traveller = newPlayer("Voyageuse", 8)) {
            traveller.client().send(OPEN_LIST);
            String list = readUntilPrefix(traveller.client(), "WC");
            assertThat(list).startsWith("WC" + ASTRUB + '|').contains("|" + ASTRUB + ";0");

            int destination = world.queryForList("SELECT map_id FROM waypoints WHERE map_id <> ?", Integer.class, ASTRUB)
                    .stream().filter(map -> list.contains("|" + map + ';')).findFirst().orElseThrow();
            String fare = list.substring(list.indexOf("|" + destination + ';')).split("[;|]")[2];
            assertThat(fare).as("a long way costs kamas").isNotEqualTo("0");
            traveller.client().send("WU" + destination);
            assertThat(readUntilPrefix(traveller.client(), "As")).as("the fare is paid")
                    .contains("|" + (START_KAMAS - Integer.parseInt(fare)) + "|");
            assertThat(readUntilPrefix(traveller.client(), "GDM")).startsWith("GDM|" + destination + '|');

            traveller.client().send("GI", OPEN_LIST);
            assertThat(readUntilPrefix(traveller.client(), "WC")).startsWith("WC" + ASTRUB + '|');
            traveller.client().send("WS");
            assertThat(readUntilPrefix(traveller.client(), "WS")).isEqualTo("WS" + destination);
            assertThat(readUntilPrefix(traveller.client(), "Im")).isEqualTo("Im06");
            assertThat(readUntilPrefix(traveller.client(), "TT")).as("tip").isEqualTo("TT26");

            traveller.client().send(OPEN_LIST);
            assertThat(readUntilPrefix(traveller.client(), "WC")).startsWith("WC" + destination + '|');
        }
    }
}
