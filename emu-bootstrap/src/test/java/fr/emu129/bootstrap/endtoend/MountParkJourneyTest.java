package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

/** L'étable de l'enclos public de Bonta, avec les paquets du client : certificats, étable et monture équipée. */
class MountParkJourneyTest extends EndToEndTest {

    private static final int TAMING = 414;
    private static final int CAPTURE_NET = 597;
    private static final int WEAPON_SLOT = 1;
    private static final int WILD_ALMOND = 171;
    private static final int WILD_CERTIFICATE = 7807;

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
            assertThat(readUntilPrefix(rider.client(), "Rq")).isEqualTo("Rq0,100;0,10;2,0,0,0");
            long first = Long.parseLong(opened.substring("ECK16|~~".length(), opened.indexOf(':')));
            long second = Long.parseLong(opened.split(";")[1].split(":")[0]);

            rider.client().send("Efm0|1|" + first);
            assertThat(readUntilPrefix(rider.client(), "Ef")).isEqualTo("Ef0-" + first);
            assertThat(readUntilPrefix(rider.client(), "Ef")).startsWith("Ef1+" + first + ':');
            assertThat(readUntilPrefix(rider.client(), "Rq")).isEqualTo("Rq1,100;0,10;1,0,0,0");

            rider.client().send("Efm1|3|" + first);
            assertThat(readUntilPrefix(rider.client(), "Re")).startsWith("Re+" + first + ':');
            rider.client().send("Efm0|3|" + second);
            assertThat(readUntilPrefix(rider.client(), "Re")).as("one is already equipped").isEqualTo("ReE+");

            rider.client().send("Efr0|" + second + "|Foudre");
            assertThat(readUntilPrefix(rider.client(), "Ef")).isEqualTo("Ef0-" + second);
            assertThat(readUntilPrefix(rider.client(), "Ef")).startsWith("Ef0+" + second + ':').contains(":Foudre:");
            rider.client().send("Eff0|" + second);
            assertThat(readUntilPrefix(rider.client(), "Rq")).isEqualTo("Rq0,100;0,10;0,0,0,0");

            assertThat(save.queryForObject("SELECT COUNT(*) FROM mounts WHERE character_id = ?", Integer.class,
                    rider.id())).isEqualTo(1);
            rider.client().send("EV");
            assertThat(readUntilPrefix(rider.client(), "EV")).isEqualTo("EV");
        }
    }

    /** Baffeur de la cité : la dragodinde qu'on laisse en liberté entre en 567, le baffeur est en 583. */
    @Test
    void aMountLivesInThePaddockAndUsesWhatLiesThere() throws Exception {
        try (TestPlayer breeder = newPlayer("Eleveuse", 8); TestPlayer visitor = newPlayer("Visiteur", 8)) {
            breeder.command("ITEM " + EBONY_CERTIFICATE).command("ITEM 7741").command("ITEM 1782 5")
                    .command("TELEPORT " + PARK_MAP);
            visitor.command("TELEPORT " + PARK_MAP);
            breeder.client().send("GI");
            assertThat(readUntilPrefix(breeder.client(), "GDO")).startsWith("GDO+").contains(";7761;1;1500;1500");

            breeder.client().send("GA500605;175");
            String opened = readUntilPrefix(breeder.client(), "ECK");
            long mount = Long.parseLong(opened.substring("ECK16|~~".length(), opened.indexOf(':')));
            breeder.client().send("Efm0|2|" + mount);
            assertThat(readUntilPrefix(breeder.client(), "Ef2")).startsWith("Ef2+" + mount + ':');
            assertThat(readUntilPrefix(breeder.client(), "Rq")).isEqualTo("Rq0,100;1,10;0,0,0,0");
            assertThat(readUntilPrefix(visitor.client(), "GM|+567"))
                    .isEqualTo("GM|+567;1;0;" + (-1_000_000 - mount) + ";SansNom;-9;7002^100;Eleveuse;1;3");
            breeder.client().send("EV");

            long stroker = save.queryForObject("SELECT id FROM character_items WHERE character_id = ? AND template_id = 7741",
                    Long.class, breeder.id());
            breeder.client().send("OU" + stroker + "||490");
            assertThat(readUntilPrefix(visitor.client(), "GDO+490")).startsWith("GDO+490;7741;1;");
            assertThat(save.queryForObject("SELECT COUNT(*) FROM mount_park_objects WHERE map_id = ?", Integer.class,
                    PARK_MAP)).isEqualTo(1);

            breeder.client().send("Rp" + (-1_000_000 - mount));
            assertThat(readUntilPrefix(breeder.client(), "Rd")).startsWith("Rd" + mount + ':');
            breeder.command("EMOTE 10");
            breeder.client().send("eU10");
            assertThat(readUntilPrefix(visitor.client(), "GA0;1;-")).startsWith("GA0;1;" + (-1_000_000 - mount) + ";a");
        }
    }

    /** Une Amande sauvage, apprivoisée avec le filet en main : 35 + 10 + 15 % de chances de la capturer. */
    @Test
    void aWildMountIsCaughtWithANetAndJoinsTheCertificates() throws Exception {
        try (TestPlayer hunter = newPlayer("Dompteuse", 8)) {
            hunter.level(100).spell(TAMING, 6).wear(CAPTURE_NET, WEAPON_SLOT);
            hunter.attack(WILD_ALMOND);
            hunter.cast(TAMING, TestPlayer.PLAYER_CELL);

            // Tous les tirages au plus bas : celui de la capture réussit.
            dice.next(0, 0, 0, 0);
            hunter.client().send("BAWIN");
            assertThat(readUntilPrefix(hunter.client(), "GE")).contains(WILD_CERTIFICATE + "~1");

            assertThat(save.queryForList("SELECT template_id FROM character_items WHERE character_id = ?",
                    Integer.class, hunter.id())).contains(WILD_CERTIFICATE).doesNotContain(CAPTURE_NET);
            hunter.command("TELEPORT " + PARK_MAP);
            hunter.client().send("GA500605;175");
            String wild = readUntilPrefix(hunter.client(), "ECK").split("~~")[1];
            assertThat(wild.split(":")[1]).as("race").isEqualTo("1");
            assertThat(wild.split(":")[8]).as("cannot be ridden").isEqualTo("0");
            assertThat(wild.split(":")[10]).as("wild").isEqualTo("1");
        }
    }
}
