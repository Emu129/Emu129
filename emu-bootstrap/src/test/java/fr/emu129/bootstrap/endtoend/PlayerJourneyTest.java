package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import fr.emu129.protocol.codec.ConnectionKey;
import fr.emu129.protocol.codec.PasswordCipher;

/** Parcours complet d'un client, sur l'application assemblée : de la connexion à l'entrée en jeu. */
class PlayerJourneyTest extends EndToEndTest {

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

            try (FakeClient second = joinGameServer("voisin")) {
                String iopId = createCharacter(second, "bou-tal|8|1|16711680|-1|255");
                String seenBySecond = enterGame(second, iopId, "Bou-Tal");
                assertThat(seenBySecond).startsWith("GM|+311;1;0;" + archerId + ";Archer;")
                        .contains("|+311;1;0;" + iopId + ";Bou-Tal;8;81^100;1;");
                assertThat(first.read()).startsWith("GM|+311;1;0;" + iopId + ";Bou-Tal;");

                second.send("BM*|Salut l'archer !|");
                String message = "cMK|" + iopId + "|Bou-Tal|Salut l'archer !|";
                assertThat(second.read()).isEqualTo(message);
                assertThat(first.read()).isEqualTo(message);

                // Deux dés à six faces : les dés pipés donnent douze. Le second lancer vient trop tôt.
                second.send("Yd2|6|*");
                String roll = "YdK|" + iopId + "|Bou-Tal|2|6|12";
                assertThat(second.read()).isEqualTo(roll);
                assertThat(first.read()).isEqualTo(roll);
                second.send("Yd1|20|*");
                assertThat(second.read()).isEqualTo("YdE|DICE_ERROR_RATE_LIMITED|3");
                second.send("Yd11|6|*");
                assertThat(second.read()).isEqualTo("YdE|DICE_ERROR_MAX_DICES_COUNT|10");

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
                assertThat(first.read()).isEqualTo("hP652|?;1");
                assertThat(first.read()).isEqualTo("hP653|?;1");
                assertThat(first.read()).isEqualTo("GDK");
                assertThat(first.read()).isEqualTo("fC0");
            }
        }
    }

    @Test
    void gameMasterGivesHimselfAHatAndOthersSeeItOnHisHead() throws Exception {
        // La base monde des tests n'a pas encore d'objets : un modèle d'essai suffit.
        JdbcTemplate world = database("world.db");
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
            List<String> given = readUntil(first, "BAT21 × Coiffe d'essai (990001), jet parfait dans le sac de Gardien.");
            assertThat(given).first().asString().startsWith("OAKO").endsWith("~" + hat + "~1~~7d#14#0#0#0d0+20");
            assertThat(given).contains("Ow5|1000", "Im021;1~990001");
            String itemId = String.valueOf(Long.parseLong(given.getFirst().substring(4).split("~")[0], 16));

            first.send("OM" + itemId + "|6");
            assertThat(first.read()).isEqualTo("OM" + itemId + "|6");
            assertThat(first.read()).isEqualTo("Oa" + gardienId + "|," + hat + ",,,");
            assertThat(first.read()).startsWith("As").contains("|275,275|");
            assertThat(first.read()).isEqualTo("Ow5|1000");

            try (FakeClient second = joinGameServer("voisin")) {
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
    void aSavedEquipmentSetIsWornAgainAtOnce() throws Exception {
        JdbcTemplate world = database("world.db");
        world.update("INSERT INTO item_types (id, super_type_id, name) VALUES (9902, 10, 'Chapeau rapide')");
        world.update("INSERT INTO item_templates (id, type_id, name, level, weight, price) "
                + "VALUES (990002, 9902, 'Coiffe rapide', 1, 5, 100)");
        world.update("INSERT INTO item_template_effects (template_id, position, effect_id, min_value, max_value) "
                + "VALUES (990002, 0, 125, 10, 20)");

        try (FakeClient client = joinGameServer()) {
            String id = createCharacter(client, "rapide|8|0|-1|-1|-1");
            enterGame(client, id, "Rapide");
            new TestPlayer(client, id, "Rapide").wear(990002, 6);

            client.send("xE0|3|Vitalité");
            String saved = client.read();
            assertThat(saved).startsWith("xC0|3|Vitalité|").endsWith("~1~6~7d#14#0#0#0d0+20;");
            String itemId = String.valueOf(Long.parseLong(saved.split("\\|")[3].split("~")[0], 16));
            client.send("OM" + itemId + "|-1");
            readUntilPrefix(client, "Ow");

            client.send("xL0");
            assertThat(client.read()).isEqualTo("OM" + itemId + "|6");
            assertThat(readUntilPrefix(client, "xL")).isEqualTo("xL0|");
        }
    }

    @Test
    void anItemOfTheBarIsStillThereAfterReconnecting() throws Exception {
        JdbcTemplate world = database("world.db");
        world.update("INSERT INTO item_types (id, super_type_id, name) VALUES (9903, 9, 'Ressource de barre')");
        world.update("INSERT INTO item_templates (id, type_id, name, level, weight, price) "
                + "VALUES (990003, 9903, 'Eau de barre', 1, 1, 10)");

        createAccount("barre", 1);
        String id;
        try (FakeClient client = joinGameServer("barre")) {
            id = createCharacter(client, "barre|8|0|-1|-1|-1");
            enterGame(client, id, "Barre");
            client.send("BAITEM 990003");
            String added = readUntilPrefix(client, "OAKO");
            long itemId = Long.parseLong(added.substring(4).split("~")[0], 16);

            client.send("OrA5;" + itemId);
            assertThat(readUntilPrefix(client, "Or")).isEqualTo("OrA5;990003;0;");
        }
        try (FakeClient client = joinGameServer("barre")) {
            client.send("AS" + id);
            assertThat(readUntilPrefix(client, "Or")).isEqualTo("OrA5;990003;0;");
        }
    }

    @Test
    void gameMasterTakesATitleAndAStaffNameThatEveryoneSeesAtOnce() throws Exception {
        try (FakeClient first = joinGameServer()) {
            String sentinelleId = createCharacter(first, "sentinelle|8|0|-1|-1|-1");
            enterGame(first, sentinelleId, "Sentinelle");

            try (FakeClient second = joinGameServer("voisin")) {
                String iopId = createCharacter(second, "passant|8|1|-1|-1|-1");
                enterGame(second, iopId, "Passant");
                assertThat(first.read()).startsWith("GM|+311;1;0;" + iopId + ";Passant;");

                first.send("BATITLE 8");
                assertThat(second.read()).startsWith("GM|-" + sentinelleId + "|+")
                        .contains(";" + sentinelleId + ";Sentinelle;8,8;");

                first.send("BARENAME [Admin]Sentinelle");
                assertThat(second.read()).startsWith("GM|-" + sentinelleId + "|+")
                        .contains(";" + sentinelleId + ";[Admin]Sentinelle;8,8;");
                // Son propre client recharge le personnage, comme à la sélection, puis recrée son contexte.
                List<String> reloaded = readUntil(first, "BAT2Sentinelle s'appelle désormais [Admin]Sentinelle.");
                assertThat(reloaded).anySatisfy(message -> assertThat(message)
                        .startsWith("ASK|" + sentinelleId + "|[Admin]Sentinelle|"));
                first.send("GC1");
                assertThat(first.read()).isEqualTo("GCK|1|[Admin]Sentinelle");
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
            assertThat(list).contains("|" + id + ";Sadida;42;101;-1;-1;-1;,,,,;0;4007;;;");

            game.send("AAsadida|10|1|-1|-1|-1");
            assertThat(game.read()).isEqualTo("AAEa");

            game.send("AD" + id + "|admin");
            assertThat(game.read()).doesNotContain("Sadida");
        }
    }

    @Test
    void loggingInFromAnotherComputerDisconnectsTheFirstOne() throws Exception {
        try (FakeClient firstComputer = joinGameServer()) {
            String id = createCharacter(firstComputer, "nomade|10|1|-1|-1|-1");
            enterGame(firstComputer, id, "Nomade");

            try (FakeClient login = new FakeClient(servers.loginPort())) {
                assertThat(sendCredentials(login, "admin")).isEqualTo("AlEd");
                assertThat(login.isClosedByServer()).isTrue();
            }
            assertThat(readUntilClosed(firstComputer)).isTrue();

            try (FakeClient secondComputer = joinGameServer()) {
                returnToGame(secondComputer, id, "Nomade");
            }
        }
    }

    /** Vide ce que le serveur a encore envoyé, puis dit s'il a fermé la connexion. */
    private static boolean readUntilClosed(FakeClient client) throws Exception {
        while (true) {
            try {
                client.read();
            } catch (java.net.SocketTimeoutException silent) {
                return false;
            } catch (java.io.IOException closed) {
                return true;
            }
        }
    }
}
