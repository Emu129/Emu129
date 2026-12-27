package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

/** L'étable de l'enclos public de Bonta, avec les paquets du client : certificats, étable et monture équipée. */
class MountParkJourneyTest extends EndToEndTest {

    private static final int EBONY_CERTIFICATE = 7808;
    private static final int EBONY = 3;
    /** Enclos public de Bonta : sa barrière est sur la cellule 605. */
    private static final int PARK_MAP = 8743;

    private final JdbcTemplate save = database("test.db");

    @Test
    void mountsMoveBetweenCertificatesStableAndRider() throws Exception {
        try (TestPlayer rider = newPlayer("Eleveur", 8)) {
            rider.command("ITEM " + EBONY_CERTIFICATE + " 2").command("TELEPORT " + PARK_MAP);
            rider.client().send("GI");
            readUntilPrefix(rider.client(), "GDK");

            rider.client().send("GA500605;175");
            String opened = readUntilPrefix(rider.client(), "ECK");
            assertThat(opened).startsWith("ECK16|~~").contains(":" + EBONY + ":").endsWith(":1:-1");
            assertThat(opened.split(";")).as("each blank certificate now holds a mount").hasSize(2);
            assertThat(readUntilPrefix(rider.client(), "Rq")).isEqualTo("Rq0,100;0,5;2,0,0,0");
            long first = Long.parseLong(opened.substring("ECK16|~~".length(), opened.indexOf(':')));
            long second = Long.parseLong(opened.split(";")[1].split(":")[0]);

            rider.client().send("Efm0|1|" + first);
            assertThat(readUntilPrefix(rider.client(), "Ef")).isEqualTo("Ef0-" + first);
            assertThat(readUntilPrefix(rider.client(), "Ef")).startsWith("Ef1+" + first + ':');
            assertThat(readUntilPrefix(rider.client(), "Rq")).isEqualTo("Rq1,100;0,5;1,0,0,0");

            rider.client().send("Efm1|3|" + first);
            assertThat(readUntilPrefix(rider.client(), "Re")).startsWith("Re+" + first + ':');
            rider.client().send("Efm0|3|" + second);
            assertThat(readUntilPrefix(rider.client(), "Re")).as("one is already equipped").isEqualTo("ReE+");

            rider.client().send("Efr0|" + second + "|Foudre");
            assertThat(readUntilPrefix(rider.client(), "Ef")).isEqualTo("Ef0-" + second);
            assertThat(readUntilPrefix(rider.client(), "Ef")).startsWith("Ef0+" + second + ':').contains(":Foudre:");
            rider.client().send("Eff0|" + second);
            assertThat(readUntilPrefix(rider.client(), "Rq")).isEqualTo("Rq0,100;0,5;0,0,0,0");

            assertThat(save.queryForObject("SELECT COUNT(*) FROM mounts WHERE character_id = ?", Integer.class,
                    rider.id())).isEqualTo(1);
            rider.client().send("EV");
            assertThat(readUntilPrefix(rider.client(), "EV")).isEqualTo("EV");
        }
    }
}
