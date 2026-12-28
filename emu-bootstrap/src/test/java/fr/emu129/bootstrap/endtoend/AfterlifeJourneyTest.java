package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

/** De la mort à la résurrection, avec les paquets du client. */
class AfterlifeJourneyTest extends EndToEndTest {

    /** Carte du coin des Tofus, au nord d'Astrub : la statue de phénix la plus proche de la ville. */
    private static final int ASTRUB_PHOENIX_MAP = 8534;
    private static final int SKIN = 6;
    private static final int RESTRICTIONS = 18;
    private static final String GHOST = "8004^100";

    private final JdbcTemplate save = database("test.db");

    @Test
    void aSoulLeavesItsTombForTheNearestPhoenix() throws Exception {
        String id;
        try (TestPlayer player = newPlayer("Defunt", 8)) {
            id = player.id();
            player.client().send("BAENERGY 0");
            assertThat(readUntilPrefix(player.client(), "AR")).isEqualTo("AR6zr");
            assertThat(readUntilPrefix(player.client(), "M1")).isEqualTo("M112||");
            assertThat(readUntilPrefix(player.client(), "TT")).as("tip").isEqualTo("TT25");
            assertThat(lookOf(player.client(), id, "GM|~")[SKIN]).as("tomb of a male Iop").isEqualTo("83^100");
            player.client().send("GA001cfu");
            assertThat(readUntilPrefix(player.client(), "GA;")).isEqualTo("GA;0");

            player.client().send("GF");
            assertThat(readUntilPrefix(player.client(), "M1")).isEqualTo("M115||");
            assertThat(readUntilPrefix(player.client(), "TT")).as("tip").isEqualTo("TT14");
            assertThat(readUntilPrefix(player.client(), "GDM|")).startsWith("GDM|" + ASTRUB_PHOENIX_MAP + '|');
        }
        assertThat(save.queryForObject("SELECT life_state FROM characters WHERE id = ?", String.class, id))
                .isEqualTo("GHOST");

        try (FakeClient back = joinGameServer("defunt")) {
            back.send("AS" + id, "GC1", "GI");
            String[] ghost = lookOf(back, id, "GM|+");
            assertThat(ghost[SKIN]).isEqualTo(GHOST);
            assertThat(ghost[RESTRICTIONS]).as("slow, and untouchable").isEqualTo("3j");
            assertThat(readUntilPrefix(back, "AR")).isEqualTo("AR6zr");

            back.send("BAENERGY MAX");
            assertThat(readUntilPrefix(back, "AR")).isEqualTo("AR6bk");
            assertThat(readUntilPrefix(back, "Im")).isEqualTo("Im033");
            assertThat(lookOf(back, id, "GM|~")[SKIN]).isEqualTo("80^100");
        }
    }

    private static String[] lookOf(FakeClient client, String characterId, String prefix) throws Exception {
        return Arrays.stream(readUntilPrefix(client, prefix).split("\\|"))
                .map(actor -> actor.split(";"))
                .filter(fields -> fields.length > RESTRICTIONS && fields[3].equals(characterId))
                .findFirst().orElseThrow();
    }
}
