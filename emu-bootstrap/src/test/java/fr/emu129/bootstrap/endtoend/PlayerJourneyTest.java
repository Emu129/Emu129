package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.sqlite.SQLiteDataSource;

import fr.emu129.bootstrap.config.ServersLifecycle;
import fr.emu129.protocol.codec.AddressCipher;
import fr.emu129.protocol.codec.ConnectionKey;
import fr.emu129.protocol.codec.PasswordCipher;

/** Parcours complet d'un client, sur l'application assemblée : de la connexion à l'entrée en jeu. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE, properties = {
    "emu.login.port=0",
    "emu.game.port=0",
    "emu.plugins.enabled=start-boost",
    "emu.plugins.settings.start-boost.level=42",
})
class PlayerJourneyTest {

    private static final String SUBSCRIPTION = "ALK31536000000";

    @TempDir
    static Path databaseDirectory;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",
                () -> "jdbc:sqlite:" + databaseDirectory.resolve("test.db") + "?foreign_keys=true");
        registry.add("emu.world.database.url", () -> "jdbc:sqlite:" + databaseDirectory.resolve("world.db"));
    }

    @Autowired
    private ServersLifecycle servers;

    private String logIn() throws Exception {
        try (FakeClient login = new FakeClient(servers.loginPort())) {
            String hello = login.read();
            assertThat(hello).startsWith("HC").hasSize(2 + ConnectionKey.LENGTH);
            ConnectionKey key = new ConnectionKey(hello.substring(2));

            login.send("1.29.1", "admin", PasswordCipher.encrypt("admin", key), "Af");
            assertThat(login.read()).isEqualTo("AdAdmin");
            assertThat(login.read()).isEqualTo("Ac0");
            assertThat(login.read()).isEqualTo("AH1;1;110;1");
            assertThat(login.read()).isEqualTo("AlK1");
            assertThat(login.read()).isEqualTo("AQQuelle+est+la+réponse+?");
            assertThat(login.read()).isEqualTo("Af1|1|0|1|1");

            login.send("Ax");
            assertThat(login.read()).startsWith("AxK31536000000");

            login.send("AX1");
            String address = login.read();
            assertThat(address).startsWith("AXK");
            assertThat(AddressCipher.decryptIp(address.substring(3, 11))).isEqualTo("127.0.0.1");
            assertThat(AddressCipher.decryptPort(address.substring(11, 14))).isEqualTo(servers.gamePort());
            return address.substring(14);
        }
    }

    /** Se connecte au serveur de jeu avec un nouveau ticket et lit la liste des personnages. */
    private FakeClient joinGameServer() throws Exception {
        String ticket = logIn();
        FakeClient game = new FakeClient(servers.gamePort());
        assertThat(game.read()).isEqualTo("HG");
        game.send("AT" + ticket);
        assertThat(game.read()).isEqualTo("ATK0");
        game.send("Ak0", "AV");
        assertThat(game.read()).isEqualTo("AV0");
        game.send("AL");
        assertThat(game.read()).startsWith(SUBSCRIPTION);
        return game;
    }

    private static String createCharacter(FakeClient game, String creation) throws Exception {
        game.send("AA" + creation);
        assertThat(game.read()).isEqualTo("AAK");
        String[] entries = game.read().split("\\|");
        return entries[entries.length - 1].split(";")[0];
    }

    private static List<String> readUntil(FakeClient client, String last) throws Exception {
        List<String> messages = new ArrayList<>();
        String message;
        do {
            message = client.read();
            messages.add(message);
        } while (!message.equals(last));
        return messages;
    }

    /** Sélectionne le personnage et entre sur sa carte ; renvoie la description de la carte (GM). */
    private static String enterGame(FakeClient game, String id, String name) throws Exception {
        game.send("AS" + id);
        assertThat(game.read()).startsWith("ASK|" + id + "|" + name + "|");
        assertThat(readUntil(game, "ILS2000")).contains("Rx0", "ZS0", "cC+*#%!pi$:?^@¤", "eL7667711|0", "Im189");

        game.send("GC1");
        assertThat(game.read()).isEqualTo("GCK|1|" + name);
        // Niveau 42 (plugin start-boost) : expérience du niveau 42 et du 43 dans la base monde.
        assertThat(game.read()).startsWith("As2250000,2250000,2530000|1000000|205|41|");
        assertThat(game.read()).startsWith("GDM|7411|0711291819|").hasSize("GDM|7411|0711291819|".length() + 438);
        assertThat(game.read()).isEqualTo("fC0");

        game.send("GI");
        String actors = game.read();
        assertThat(game.read()).isEqualTo("GDK");
        assertThat(game.read()).isEqualTo("fC0");
        return actors;
    }

    @Test
    void wrongPasswordIsRefused() throws Exception {
        try (FakeClient login = new FakeClient(servers.loginPort())) {
            ConnectionKey key = new ConnectionKey(login.read().substring(2));
            login.send("1.29.1", "admin", PasswordCipher.encrypt("wrong", key));
            assertThat(login.read()).isEqualTo("AlEf");
            assertThat(login.isClosedByServer()).isTrue();
        }
    }

    @Test
    void twoPlayersMeetAndChatOnTheStartMap() throws Exception {
        try (FakeClient first = joinGameServer()) {
            String archerId = createCharacter(first, "archer|9|0|-1|-1|-1");
            // Sur la carte de départ : l'archer, puis le PNJ 537 placé en cellule 350.
            assertThat(enterGame(first, archerId, "Archer"))
                    .startsWith("GM|+311;1;0;" + archerId + ";Archer;9;90^100;0;0,0,0," + (42 + Long.parseLong(archerId))
                            + ";-1;-1;-1;,,,,;0;;;;;0;;;|")
                    .containsPattern("\\|\\+350;1;0;-\\d+;537;-4;");

            try (FakeClient second = joinGameServer()) {
                String iopId = createCharacter(second, "bou-tal|8|1|16711680|-1|255");
                String seenBySecond = enterGame(second, iopId, "Bou-Tal");
                assertThat(seenBySecond).startsWith("GM|+311;1;0;" + archerId + ";Archer;")
                        .contains("|+311;1;0;" + iopId + ";Bou-Tal;8;81^100;1;");
                assertThat(first.read()).startsWith("GM|+311;1;0;" + iopId + ";Bou-Tal;");

                second.send("BM*|Salut l'archer !|");
                String message = "cMK|" + iopId + "|Bou-Tal|Salut l'archer !|";
                assertThat(second.read()).isEqualTo(message);
                assertThat(first.read()).isEqualTo(message);

                // L'archer descend de cinq cases vers le sud (311 -> 456), jusqu'à la sortie vers 7412.
                first.send("GA001chi");
                String movement = "GA0;1;" + archerId + ";ae3chi";
                assertThat(first.read()).isEqualTo(movement);
                assertThat(second.read()).isEqualTo(movement);

                first.send("GKK0");
                assertThat(first.read()).isEqualTo("GA;2;" + archerId + ";");
                assertThat(first.read()).startsWith("GDM|7412|");
                assertThat(first.read()).isEqualTo("fC0");
                assertThat(second.read()).isEqualTo("GM|-" + archerId);

                first.send("GI");
                // Sur la carte d'arrivée : ses deux PNJ et des groupes de monstres.
                assertThat(first.read()).startsWith("GM|+36;2;0;" + archerId + ";Archer;").doesNotContain("Bou-Tal")
                        .containsPattern("\\|\\+216;3;0;-\\d+;807;-4;")
                        .containsPattern("\\|\\+386;1;0;-\\d+;474;-4;")
                        .containsPattern("\\|\\+\\d+;[1357];0;-\\d+;[\\d,]+;-3;");
                assertThat(first.read()).isEqualTo("GDK");
                assertThat(first.read()).isEqualTo("fC0");
            }
        }
    }

    @Test
    void gameMasterGivesHimselfAHatAndOthersSeeItOnHisHead() throws Exception {
        // La base monde des tests n'a pas encore d'objets : un modèle d'essai suffit.
        SQLiteDataSource worldDatabase = new SQLiteDataSource();
        worldDatabase.setUrl("jdbc:sqlite:" + databaseDirectory.resolve("world.db"));
        JdbcTemplate world = new JdbcTemplate(worldDatabase);
        world.update("INSERT INTO item_types (id, super_type_id, name) VALUES (9901, 10, 'Chapeau test')");
        world.update("INSERT INTO item_templates (id, type_id, name, level, weight, price) "
                + "VALUES (990001, 9901, 'Coiffe d''essai', 1, 5, 100)");
        world.update("INSERT INTO item_template_effects (template_id, position, effect_id, min_value, max_value) "
                + "VALUES (990001, 0, 125, 10, 20)");
        String hat = Integer.toHexString(990001);

        try (FakeClient first = joinGameServer()) {
            String gardienId = createCharacter(first, "gardien|8|0|-1|-1|-1");
            enterGame(first, gardienId, "Gardien");

            first.send("BAITEM 990001 MAX");
            List<String> given = readUntil(first, "BAT21 × Coiffe d'essai (990001), jet parfait dans ton sac.");
            assertThat(given).first().asString().startsWith("OAKO").endsWith("~" + hat + "~1~~7d#14#0#0#0d0+20");
            assertThat(given).contains("Ow5|1000", "Im021;1~990001");
            String itemId = String.valueOf(Long.parseLong(given.getFirst().substring(4).split("~")[0], 16));

            first.send("OM" + itemId + "|6");
            assertThat(first.read()).isEqualTo("OM" + itemId + "|6");
            assertThat(first.read()).isEqualTo("Oa" + gardienId + "|," + hat + ",,,");
            assertThat(first.read()).startsWith("As").contains("|275,275|");
            assertThat(first.read()).isEqualTo("Ow5|1000");

            try (FakeClient second = joinGameServer()) {
                String iopId = createCharacter(second, "voisin|8|1|-1|-1|-1");
                assertThat(enterGame(second, iopId, "Voisin")).contains(";Gardien;8;80^100;0;0,0,0,"
                        + (42 + Long.parseLong(gardienId)) + ";-1;-1;-1;," + hat + ",,,;");
                assertThat(first.read()).startsWith("GM|+311;1;0;" + iopId + ";Voisin;");

                first.send("OM" + itemId + "|-1");
                assertThat(first.read()).isEqualTo("OM" + itemId + "|");
                assertThat(second.read()).isEqualTo("Oa" + gardienId + "|,,,,");
            }
        }
    }

    @Test
    void charactersAreCreatedAndDeleted() throws Exception {
        try (FakeClient game = joinGameServer()) {
            game.send("AP");
            assertThat(game.read()).startsWith("APK");

            game.send("AAsadida|10|1|-1|-1|-1");
            assertThat(game.read()).isEqualTo("AAK");
            String list = game.read();
            String id = list.substring(list.lastIndexOf('|') + 1).split(";")[0];
            assertThat(list).contains("|" + id + ";Sadida;42;101;-1;-1;-1;,,,,;0;1;;;");

            game.send("AAsadida|10|1|-1|-1|-1");
            assertThat(game.read()).isEqualTo("AAEa");

            game.send("AD" + id + "|admin");
            assertThat(game.read()).doesNotContain("Sadida");
        }
    }
}
