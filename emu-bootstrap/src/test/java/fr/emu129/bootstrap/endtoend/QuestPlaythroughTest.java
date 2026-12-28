package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import fr.emu129.application.port.out.MapRepository;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.protocol.codec.PathCodec;

/** Ce qu'il faut pour jouer une quête comme un client, sur la vraie base monde : PNJ, dialogues, combats, journal. */
abstract class QuestPlaythroughTest extends EndToEndTest {

    protected static final int START_MAP = 7411;

    /** Direction du client selon l'écart entre deux cellules voisines. */
    protected static final Map<Integer, Integer> DIRECTIONS = Map.of(15, 1, 14, 3, -15, 5, -14, 7);

    @Autowired
    private MapRepository maps;

    protected final JdbcTemplate world = database("world.db");

    protected void talk(TestPlayer player, int npc, int expectedQuestion) throws Exception {
        int map = world.queryForObject("SELECT MIN(map_id) FROM npc_placements WHERE template_id = ?", Integer.class,
                npc);
        talkOn(player, map, npc, expectedQuestion);
    }

    /** Rejoint ce PNJ et lui parle : il doit accueillir le joueur par cette question. */
    protected void talkOn(TestPlayer player, int map, int npc, int expectedQuestion) throws Exception {
        assertThat(greet(player, map, npc).split("[;|]")[0]).as("NPC " + npc).isEqualTo("DQ" + expectedQuestion);
    }

    /**
     * Rejoint ce PNJ, lui parle et rend la réponse du serveur : « DQquestion;paramètres|réponse;réponse », ou « DCE »
     * s'il est muet.
     */
    protected String greet(TestPlayer player, int map, int npc) throws Exception {
        player.client().send("DV");
        int cell = world.queryForObject("""
                SELECT MIN(cell_id) FROM (SELECT cell_id, map_id, template_id FROM npc_placements
                    UNION SELECT cell_id, map_id, template_id FROM event_npcs) AS placed
                WHERE map_id = ? AND template_id = ?""", Integer.class, map, npc);
        String actorId = actorOf(npc, goTo(player, map, cell));
        player.client().send("DC" + actorId);
        String reply;
        do {
            reply = player.client().read();
        } while (!reply.startsWith("DQ") && !reply.equals("DCE"));
        return reply;
    }

    /** Numéro que porte ce PNJ parmi ces messages, reçus en arrivant sur sa carte. */
    static String actorOf(int npc, List<String> arrival) {
        return arrival.stream()
                .filter(message -> message.startsWith("GM"))
                .flatMap(message -> Arrays.stream(message.split("\\|")))
                .map(actor -> actor.split(";"))
                .filter(actor -> actor.length > 5 && actor[4].equals(String.valueOf(npc)) && actor[5].startsWith("-4"))
                .map(actor -> actor[3])
                .findFirst().orElseThrow(() -> new AssertionError("NPC " + npc + " is not there"));
    }

    protected static void answer(TestPlayer player, int question, int answer, int nextQuestion) throws Exception {
        player.client().send("DR" + question + '|' + answer);
        assertAsked(player, nextQuestion, "answer " + answer);
    }

    protected static void assertAsked(TestPlayer player, int question, String cause) throws Exception {
        String asked = readUntilPrefix(player.client(), "DQ");
        assertThat(asked.split("[;|]")[0]).as(cause).isEqualTo("DQ" + question);
    }

    /** Donne une réponse qui ferme le dialogue. */
    protected static void leave(TestPlayer player, int question, int answer) throws Exception {
        player.client().send("DR" + question + '|' + answer);
        assertThat(player.readThrough("DV")).as("answer " + answer).noneMatch(message -> message.startsWith("DQ"));
    }

    /** Rejoint cette carte et demande qui s'y trouve, comme le client. */
    protected static List<String> goTo(TestPlayer player, int map, int cell) throws Exception {
        player.command("TELEPORT " + map + ' ' + cell);
        player.client().send("GI");
        return player.readThrough("GDK");
    }

    /** Vainc ces monstres en un seul combat, sur la carte de départ. */
    protected static void defeat(TestPlayer player, int... monsters) throws Exception {
        goTo(player, START_MAP, TestPlayer.PLAYER_CELL);
        player.engage(monsters);
        player.command("WIN");
    }

    protected static void fightFrom(TestPlayer player, int question, int answer, boolean won) throws Exception {
        leave(player, question, answer);
        readUntilPrefix(player.client(), "GJK");
        player.client().send("GR1");
        if (won) {
            player.command("WIN");
        } else {
            player.awaitTurn();
            player.client().send("GQ");
            readUntilPrefix(player.client(), "GV");
        }
    }

    protected static void assertFinished(TestPlayer player, int quest) throws Exception {
        assertThat(isFinished(player, quest)).as("quest " + quest + " finished").isTrue();
    }

    /** D'après le journal de quêtes que voit le joueur : « quête;terminée;position ». */
    protected static boolean isFinished(TestPlayer player, int quest) throws Exception {
        player.client().send("QL");
        List<String> journal = List.of(readUntilPrefix(player.client(), "QL").split("\\|"));
        return journal.stream().anyMatch(entry -> entry.startsWith(quest + ";1"));
    }

    /** Commence cette quête et la mène au bout, par la console. */
    protected static void finish(TestPlayer player, int quest) throws Exception {
        player.command("QUEST " + quest);
        for (int step = 0; step < 10 && !isFinished(player, quest); step++) {
            player.command("QUESTNEXT " + quest);
        }
        assertFinished(player, quest);
    }

    /** Donne au joueur tout ce que les PNJ de cette quête demandent, sauf ces objets que la quête procure elle-même. */
    protected void supply(TestPlayer player, int quest, Integer... givenByTheQuest) throws Exception {
        List<Map<String, Object>> items = world.queryForList("SELECT o.item_template_id AS item, "
                + "MAX(o.quantity) AS quantity "
                + "FROM quest_objectives o JOIN quest_steps s ON s.id = o.step_id "
                + "WHERE s.quest_id = ? AND o.type IN (2, 3) GROUP BY o.item_template_id", quest);
        for (Map<String, Object> item : items) {
            if (!List.of(givenByTheQuest).contains(item.get("item"))) {
                player.command("ITEM " + item.get("item") + ' ' + item.get("quantity"));
            }
        }
    }

    protected int carried(TestPlayer player, int item) {
        return database("test.db").queryForObject("SELECT COALESCE(SUM(quantity), 0) FROM character_items "
                + "WHERE character_id = ? AND template_id = ?", Integer.class, Long.valueOf(player.id()), item);
    }

    protected int kamas(TestPlayer player) {
        return database("test.db").queryForObject("SELECT kamas FROM characters WHERE id = ?", Integer.class,
                Long.valueOf(player.id()));
    }

    /** @return faux si le joueur ne va pas jusqu'au bout du chemin */
    protected static boolean walk(TestPlayer player, int from, int cell) throws Exception {
        int step = Math.abs(cell - from) > 15 ? (cell - from) / 2 : cell - from;
        String path = PathCodec.encode(List.of(new PathCodec.Segment(DIRECTIONS.get(step), cell)));
        player.client().send("GA001" + path);
        String reply;
        do {
            reply = player.client().read();
        } while (!reply.startsWith("GA"));
        return reply.startsWith("GA0;1;" + player.id()) && reply.endsWith(PathCodec.encodeCell(cell));
    }

    protected MapLayout layoutOf(int map) {
        return MapLayout.of(maps.findById(map).orElseThrow());
    }

    protected static int neighbourOf(MapLayout layout, int cell) {
        return DIRECTIONS.keySet().stream().map(step -> cell - step)
                .filter(from -> layout.isWalkable(from) && layout.areNeighbours(from, cell)).findFirst().orElseThrow();
    }

    /** « +cellule;orientation;bonus;id;modèles;-3;… » */
    protected static List<String[]> groupsIn(List<String> arrival) {
        List<String[]> groups = new ArrayList<>();
        arrival.stream().filter(message -> message.startsWith("GM"))
                .flatMap(message -> Arrays.stream(message.split("\\|"))).map(actor -> actor.split(";"))
                .filter(actor -> actor.length > 5 && actor[5].equals("-3")).forEach(groups::add);
        return groups;
    }

    /** @return ce que le serveur a envoyé du début à la fin du combat, pour expliquer un butin qui manque */
    protected List<String> attack(TestPlayer player, int room, int cell) throws Exception {
        int start = neighbourOf(layoutOf(room), cell);
        goTo(player, room, start);
        assertThat(walk(player, start, cell)).as("step to the monsters of room " + room).isTrue();
        player.client().send("GKK0");
        readUntilPrefix(player.client(), "GJK");
        return win(player);
    }

    /** Gagne dès la phase de placement : aucun monstre n'a le temps de jouer. */
    protected static List<String> win(TestPlayer player) throws Exception {
        return player.replyTo("WIN");
    }
}
