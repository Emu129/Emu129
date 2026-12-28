package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/** Personnage de test en jeu, préparé avec les commandes de maître du jeu et joué avec les paquets du client. */
record TestPlayer(FakeClient client, String id, String name) implements AutoCloseable {

    /** Cellule de départ des personnages, et la même un pas plus au sud. */
    static final int PLAYER_CELL = 311;
    static final int TARGET_CELL = 340;
    private static final int CELLS_PER_ROW = 29;
    /** Rangées praticables sous la cible ; un groupe plus nombreux se place sur plusieurs colonnes. */
    private static final int ROWS = 4;
    /** Chemins du client entre ces deux cellules. */
    private static final String TO_TARGET_CELL = "cfu";
    private static final String TO_PLAYER_CELL = "ge3";
    private static final String STRENGTH = "10";

    /** Envoie une commande de la console, qui doit réussir. */
    TestPlayer command(String command) throws Exception {
        replyTo(command);
        return this;
    }

    /** Envoie une commande de la console, qui doit réussir, et rend tout ce que le serveur a envoyé jusqu'à sa réponse. */
    List<String> replyTo(String command) throws Exception {
        // L'heure du serveur, demandée juste après, dit que toutes les lignes de la réponse sont arrivées.
        client.send("BA" + command, "BD");
        List<String> reply = readThrough("BD");
        assertThat(reply).as(command).anyMatch(message -> message.startsWith("BAT2"));
        return reply;
    }

    TestPlayer level(int level) throws Exception {
        return command("LEVEL " + level);
    }

    TestPlayer spell(int spellId, int grade) throws Exception {
        return command("LEARNSPELL " + spellId + ' ' + grade);
    }

    /** Dépense des points de caractéristiques en force. */
    TestPlayer strength(int points) throws Exception {
        client.send("AB" + STRENGTH + '|' + points);
        EndToEndTest.readUntilPrefix(client, "As");
        return this;
    }

    /** Reçoit un objet au jet parfait et le porte à cet emplacement (numéro du client, 6 : coiffe). */
    TestPlayer wear(int templateId, int slot) throws Exception {
        client.send("BAITEM " + templateId + " MAX");
        String added = EndToEndTest.readUntilPrefix(client, "OAKO");
        long itemId = Long.parseLong(added.substring("OAKO".length()).split("~")[0], 16);
        assertThat(EndToEndTest.readUntilPrefix(client, "BAT")).startsWith("BAT2");
        client.send("OM" + itemId + '|' + slot);
        assertThat(EndToEndTest.readUntilPrefix(client, "OM")).isEqualTo("OM" + itemId + '|' + slot);
        EndToEndTest.readUntilPrefix(client, "Ow");
        return this;
    }

    /** Remet dans le sac un objet porté. */
    TestPlayer takeOff(long itemId) throws Exception {
        client.send("OM" + itemId + "|-1");
        assertThat(EndToEndTest.readUntilPrefix(client, "OM")).isEqualTo("OM" + itemId + '|');
        EndToEndTest.readUntilPrefix(client, "Ow");
        return this;
    }

    /**
     * Attaque la cible sur la carte de départ, chacun à sa place ({@link #PLAYER_CELL}, {@link #TARGET_CELL}), et
     * rend la main au premier tour du joueur.
     */
    void attack(Dummy dummy) throws Exception {
        attack(dummy.monsterId());
    }

    /** Attaque de même un groupe de vrais monstres. */
    void attack(int... monsterIds) throws Exception {
        engage(monsterIds);
        awaitTurn();
    }

    /** Attaque un groupe de monstres et s'annonce prêt : le combat commence, quel que soit le premier à jouer. */
    void engage(int... monsterIds) throws Exception {
        meet(List.of(PLAYER_CELL), monsterIds);
        client.send("GR1");
    }

    /** Attaque un groupe de monstres et reste en placement, avec ces places pour les joueurs. */
    void meet(List<Integer> places, int... monsterIds) throws Exception {
        command("FIGHTPOS CLEAR");
        for (int place : places) {
            command("FIGHTPOS ADD 1 " + place);
        }
        command("FIGHTPOS ADD 2 " + TARGET_CELL);
        for (int i = 1; i < monsterIds.length; i++) {
            command("FIGHTPOS ADD 2 " + (TARGET_CELL + i / ROWS + i % ROWS * CELLS_PER_ROW));
        }
        // Plus de groupe laissé par un autre test ; celui de la cible naît sous le joueur, qui s'écarte puis revient,
        // à moins que des monstres agressifs ne l'attaquent dès son premier pas.
        command("MOBRELOAD");
        command("MOBSPAWN " + Arrays.stream(monsterIds).mapToObj(String::valueOf).collect(Collectors.joining(" ")));
        walk(TO_TARGET_CELL);
        client.send("GA001" + TO_PLAYER_CELL);
        String walked = "GA0;1;" + id + ';';
        String reply;
        do {
            reply = client.read();
        } while (!reply.startsWith(walked) && !reply.startsWith("GJK"));
        if (reply.startsWith(walked)) {
            client.send("GKK0");
            EndToEndTest.readUntilPrefix(client, "GJK");
        }
    }

    private void walk(String path) throws Exception {
        client.send("GA001" + path);
        EndToEndTest.readUntilPrefix(client, "GA0;1;" + id + ';');
        client.send("GKK0");
    }

    void awaitTurn() throws Exception {
        EndToEndTest.readUntilPrefix(client, "GTS" + id + '|');
    }

    /** Lance un sort et renvoie tout ce que le client reçoit, jusqu'à la fin de l'action. */
    List<String> cast(int spellId, int cellId) throws Exception {
        client.send("GA300" + spellId + ';' + cellId);
        return readThrough("GAF");
    }

    void passTurn() throws Exception {
        client.send("Gt");
    }

    /** Tous les messages jusqu'au premier qui commence ainsi, compris. */
    List<String> readThrough(String prefix) throws IOException {
        List<String> messages = new ArrayList<>();
        do {
            messages.add(client.read());
        } while (!messages.getLast().startsWith(prefix));
        return messages;
    }

    /** Quitte le combat s'il dure encore : sinon le serveur le garderait ouvert en attendant une reconnexion. */
    @Override
    public void close() throws IOException {
        try (client) {
            client.send("GQ", "BD");
            readThrough("BD");
        }
    }
}
