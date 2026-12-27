package fr.emu129.bootstrap.endtoend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Chaque quête du monde jouée par un faux client, de son premier dialogue à sa fin. Le joueur lit la base monde pour
 * savoir quoi faire, mais n'avance que par ce que le serveur lui propose : une quête que rien ne donne, un objectif
 * que rien ne remplit ou un PNJ qui parle d'autre chose la laissent inachevée.
 */
class WorldQuestsTest extends QuestPlaythroughTest {

    private static final int IOP = 8;
    private static final int LAST_INCARNAM_QUEST = 200;
    private static final int FIRST_INCARNAM_QUEST = 171;
    private static final int MOST_ACTIONS = 60;
    /** Caractéristique vitalité pour le client, et points que le maître du jeu lui donne à dépenser. */
    private static final int VITALITY = 11;
    private static final int CAPITAL = 9000;
    private static final int TALK = 1;
    private static final int SHOW = 2;
    private static final int BRING = 3;
    private static final int MAP = 4;
    private static final int AREA = 5;
    private static final int ONE_FIGHT = 6;
    private static final int DEFEAT = 7;
    private static final int RETURN = 9;

    @ParameterizedTest
    @CsvSource({"Astrubien, 1, 60", "Pandaliste, 61, 125", "Chatelain, 126, 150", "Clefeur, 151, 160",
        "Bworkeur, 161, 170", "Otomaien, 201, 252"})
    void everyQuestCanBePlayedFromItsFirstDialogToItsEnd(String name, int first, int last) throws Exception {
        try (TestPlayer player = newPlayer(name, IOP)) {
            prepare(player);
            assertThat(playAll(player, questsOf(first, last, 0))).as("quests left unfinished").isEmpty();
        }
    }

    @Test
    void eachBreedHasItsOwnQuests() throws Exception {
        List<Integer> breeds = world.queryForList("SELECT DISTINCT breed_id FROM npc_quest_greetings "
                + "WHERE breed_id IS NOT NULL AND quest_id < " + FIRST_INCARNAM_QUEST, Integer.class);
        assertThat(breeds).hasSize(11);
        Map<Integer, Set<Integer>> unfinished = new HashMap<>();
        for (int breed : breeds) {
            try (TestPlayer player = newPlayer("Classe" + (char) ('a' + breed), breed)) {
                prepare(player);
                Set<Integer> left = playAll(player, questsOf(1, FIRST_INCARNAM_QUEST, breed));
                if (!left.isEmpty()) {
                    unfinished.put(breed, left);
                }
            }
        }
        assertThat(unfinished).as("quests left unfinished, by breed").isEmpty();
    }

    /** Assez de vie pour supporter le premier coup des plus gros monstres : la suite se gagne par commande. */
    private static void prepare(TestPlayer player) throws Exception {
        player.level(200).command("CAPITAL " + CAPITAL);
        player.client().send("AB" + VITALITY + '|' + CAPITAL);
        readUntilPrefix(player.client(), "As");
    }

    /** Les quêtes que donne un dialogue, hors Incarnam ; breed : réservées à cette classe, ou 0 pour toutes. */
    private Set<Integer> questsOf(int first, int last, int breed) {
        return new TreeSet<>(world.queryForList("""
                SELECT DISTINCT a.quest_id FROM dialog_answer_quests a
                WHERE a.quest_id BETWEEN ? AND ? AND a.quest_id NOT BETWEEN ? AND ?
                AND COALESCE((SELECT MAX(g.breed_id) FROM npc_quest_greetings g WHERE g.quest_id = a.quest_id), 0) = ?""",
                Integer.class, first, last, FIRST_INCARNAM_QUEST, LAST_INCARNAM_QUEST, breed));
    }

    /** Joue ces quêtes, en revenant sur celles qui en attendent une autre, et rend celles qui restent inachevées. */
    private Set<Integer> playAll(TestPlayer player, Set<Integer> quests) throws Exception {
        assertThat(quests).isNotEmpty();
        Set<Integer> left = new TreeSet<>(quests);
        boolean advanced = true;
        while (advanced && !left.isEmpty()) {
            advanced = false;
            for (int quest : List.copyOf(left)) {
                if (play(player, quest)) {
                    left.remove(quest);
                    advanced = true;
                }
            }
        }
        return left;
    }

    private boolean play(TestPlayer player, int quest) throws Exception {
        if (!isStarted(player, quest) && !sayOneOf(player, answers("quest_id = " + quest))) {
            return false;
        }
        for (int action = 0; action < MOST_ACTIONS && !isFinished(player, quest); action++) {
            List<Integer> pending = pendingObjectives(player, quest);
            // L'objectif bloqué passe en dernier : revenir voir le donneur attend souvent la fin du reste.
            Collections.rotate(pending, -action);
            if (pending.isEmpty()) {
                return false;
            }
            fulfil(player, pending.getFirst());
        }
        return isFinished(player, quest);
    }

    private void fulfil(TestPlayer player, int objective) throws Exception {
        List<Integer> replies = answers("objective_id = " + objective);
        if (!replies.isEmpty()) {
            sayOneOf(player, replies);
            return;
        }
        Map<String, Object> asked = world.queryForMap(
                "SELECT type, npc_template_id, monster_id, quantity, step_id FROM quest_objectives WHERE id = ?", objective);
        switch (number(asked, "type")) {
            case TALK, RETURN -> greet(player, number(asked, "npc_template_id"));
            case SHOW, BRING -> {
                int npc = number(asked, "npc_template_id");
                giveItems(player, "SELECT item_template_id, quantity FROM quest_objectives WHERE type IN (2, 3) "
                        + "AND step_id = ? AND npc_template_id = ?", number(asked, "step_id"), npc);
                greet(player, npc);
            }
            case MAP, AREA -> goTo(player, world.queryForObject(
                    "SELECT MIN(map_id) FROM quest_objective_maps WHERE objective_id = ?", Integer.class, objective),
                    200);
            case ONE_FIGHT, DEFEAT -> fight(player, number(asked, "monster_id"), number(asked, "quantity"));
            default -> throw new AssertionError("Nothing fulfils objective " + objective);
        }
    }

    /** Un monstre des cartes s'attaque sur place ; les autres ne se battent que si un PNJ les appelle. */
    private void fight(TestPlayer player, int monster, int quantity) throws Exception {
        int seen = world.queryForObject("SELECT (SELECT COUNT(*) FROM map_monster_candidates WHERE monster_id = ?) "
                + "+ (SELECT COUNT(*) FROM fixed_monster_group_members WHERE monster_id = ?)", Integer.class, monster, monster);
        if (seen > 0) {
            player.command("LIFE MAX");
            defeat(player, IntStream.generate(() -> monster).limit(quantity).toArray());
        } else {
            sayOneOf(player, world.queryForList(
                    "SELECT DISTINCT answer_id FROM dialog_answer_fights WHERE monster_id = ?", Integer.class, monster));
        }
    }

    private List<Integer> answers(String condition) {
        return world.queryForList("SELECT answer_id FROM dialog_answer_quests WHERE " + condition, Integer.class);
    }

    /** Va dire l'une de ces réponses au premier PNJ dont l'accueil du moment y mène. */
    private boolean sayOneOf(TestPlayer player, List<Integer> goals) throws Exception {
        for (Map<String, Object> place : world.queryForList("""
                SELECT p.map_id, p.template_id, t.greeting_question_id AS question FROM npc_placements p
                JOIN npc_templates t ON t.id = p.template_id
                UNION SELECT p.map_id, p.template_id, g.question_id FROM npc_placements p
                JOIN npc_quest_greetings g ON g.npc_template_id = p.template_id
                UNION SELECT p.map_id, p.template_id, g.question_id FROM npc_placements p
                JOIN npc_map_greetings g ON g.npc_template_id = p.template_id AND g.map_id = p.map_id""")) {
            if (place.get("question") == null || pathTo(number(place, "question"), goals).isEmpty()) {
                continue;
            }
            int asked = questionId(greet(player, number(place, "map_id"), number(place, "template_id")));
            Optional<List<Integer>> path = pathTo(asked, goals);
            if (path.isPresent()) {
                follow(player, asked, path.get());
                return true;
            }
        }
        return false;
    }

    /** Donne ces réponses, puis la première proposée tant que le PNJ a autre chose à dire. */
    private void follow(TestPlayer player, int firstQuestion, List<Integer> path) throws Exception {
        int question = firstQuestion;
        Set<Integer> asked = new HashSet<>();
        Iterator<Integer> planned = path.iterator();
        while (asked.add(question)) {
            if (!planned.hasNext() && repliesTo(question).isEmpty()) {
                return;
            }
            int answer = planned.hasNext() ? planned.next() : repliesTo(question).getFirst();
            giveItems(player, "SELECT item_template_id, quantity FROM dialog_answer_cost_items WHERE answer_id = ?", answer);
            for (int kamas : world.queryForList(
                    "SELECT kamas FROM dialog_answer_costs WHERE kamas > 0 AND answer_id = ?", Integer.class, answer)) {
                player.command("KAMAS " + kamas);
            }
            boolean fight = !world.queryForList("SELECT 1 FROM dialog_answer_fights WHERE answer_id = ?", answer).isEmpty();
            if (fight) {
                player.command("LIFE MAX");
                fightFrom(player, question, answer, true);
                return;
            }
            player.client().send("DR" + question + '|' + answer);
            String reply;
            do {
                reply = player.client().read();
            } while (!reply.startsWith("DQ") && !reply.equals("DV") && !reply.equals("DCE"));
            if (!reply.startsWith("DQ")) {
                return;
            }
            question = questionId(reply);
        }
    }

    /** Les réponses qui mènent au plus court de cette question à l'une des réponses voulues. */
    private Optional<List<Integer>> pathTo(int question, List<Integer> goals) {
        Map<Integer, List<Integer>> paths = new LinkedHashMap<>(Map.of(question, List.of()));
        Deque<Integer> waiting = new ArrayDeque<>(List.of(question));
        while (!waiting.isEmpty()) {
            int current = waiting.poll();
            for (int answer : repliesTo(current)) {
                List<Integer> path = new ArrayList<>(paths.get(current));
                path.add(answer);
                if (goals.contains(answer)) {
                    return Optional.of(path);
                }
                Integer next = nextQuestion(answer);
                if (next != null && paths.putIfAbsent(next, path) == null) {
                    waiting.add(next);
                }
            }
        }
        return Optional.empty();
    }

    private final Map<Integer, List<Integer>> replies = new HashMap<>();
    private final Map<Integer, Integer> following = new HashMap<>();

    private List<Integer> repliesTo(int question) {
        if (replies.isEmpty()) {
            world.query("SELECT question_id, answer_id FROM dialog_question_answers", rows -> {
                replies.computeIfAbsent(rows.getInt(1), key -> new ArrayList<>()).add(rows.getInt(2));
            });
        }
        return replies.getOrDefault(question, List.of());
    }

    private Integer nextQuestion(int answer) {
        if (following.isEmpty()) {
            world.query("SELECT answer_id, next_question_id FROM dialog_answer_effects WHERE next_question_id IS NOT NULL",
                    rows -> {
                        following.put(rows.getInt(1), rows.getInt(2));
                    });
        }
        return following.get(answer);
    }

    private void giveItems(TestPlayer player, String query, Object... arguments) throws Exception {
        for (Map<String, Object> item : world.queryForList(query, arguments)) {
            player.command("ITEM " + item.get("item_template_id") + ' ' + item.get("quantity"));
        }
    }

    private void greet(TestPlayer player, int npc) throws Exception {
        greet(player, world.queryForObject("SELECT MIN(map_id) FROM npc_placements WHERE template_id = ?", Integer.class,
                npc), npc);
    }

    private static int questionId(String asked) {
        return asked.equals("DCE") ? 0 : Integer.parseInt(asked.substring("DQ".length()).split("[;|]")[0]);
    }

    private static boolean isStarted(TestPlayer player, int quest) throws Exception {
        player.client().send("QL");
        return Arrays.stream(readUntilPrefix(player.client(), "QL").substring("QL".length()).split("\\|"))
                .anyMatch(entry -> entry.replace("+", "").startsWith(quest + ";"));
    }

    /** Objectifs de l'étape en cours qui restent à remplir, d'après la page du journal. */
    private static List<Integer> pendingObjectives(TestPlayer player, int quest) throws Exception {
        player.client().send("QS" + quest);
        String objectives = readUntilPrefix(player.client(), "QS").split("\\|", -1)[2];
        return Arrays.stream(objectives.split(";"))
                .filter(objective -> objective.endsWith(",0"))
                .map(objective -> Integer.valueOf(objective.split(",")[0]))
                .collect(Collectors.toCollection(ArrayList::new));
    }

    private static int number(Map<String, Object> row, String column) {
        return ((Number) row.get(column)).intValue();
    }
}
