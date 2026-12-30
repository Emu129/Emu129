package fr.emu129.temporis.parchomancy;

import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import fr.emu129.domain.item.ItemConditions;
import fr.emu129.domain.npc.AnswerAction;
import fr.emu129.domain.npc.NpcAnswer;
import fr.emu129.domain.npc.NpcQuestion;
import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.quest.ObjectiveType;
import fr.emu129.domain.quest.Quest;
import fr.emu129.domain.quest.QuestReward;
import fr.emu129.domain.quest.QuestStep;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;
import fr.emu129.plugin.api.PluginWorld;
import fr.emu129.temporis.common.SeasonTable;

/**
 * Un coffre de la salle des portails : il s'ouvre une fois, à qui porte assez de Tempotons, sans les prendre. Une quête à lui
 * seul retient qu'il est vide.
 */
record PortalChest(int rank, String name, int tokens, int cell, int gfx, int gift, String sight) {

    private static final int CHESTS = 20513;
    private static final int QUESTS = 20700;
    private static final int STEPS = 205121;
    private static final int SEEN = 215001;
    private static final int EMPTY = 215021;
    private static final int OPEN = 215031;
    private static final int LEAVE = 215041;

    static List<PortalChest> readAll() {
        List<Map<String, String>> rows = SeasonTable.read(PortalChest.class, "portal_chests.csv");
        return IntStream.range(0, rows.size()).mapToObj(rank -> of(rank, rows.get(rank))).toList();
    }

    private static PortalChest of(int rank, Map<String, String> row) {
        return new PortalChest(rank, "Coffre en " + row.get("name"), Integer.parseInt(row.get("tokens")),
                Integer.parseInt(row.get("cell")), Integer.parseInt(row.get("gfx")), Integer.parseInt(row.get("gift")),
                row.get("sight"));
    }

    static void installAnswers(PluginWorld world) {
        world.addAnswer(new NpcAnswer(LEAVE, List.of(new AnswerAction.EndDialog())));
    }

    static String sharedTexts() {
        return "D.a[%d] = \"S'éloigner.\";%n".formatted(LEAVE);
    }

    void install(PluginWorld world) {
        int npc = CHESTS + rank;
        int quest = QUESTS + rank;
        int step = STEPS + rank;
        world.addNpc(TowerInhabitant.of(Map.of("id", String.valueOf(npc), "name", name, "gfx", String.valueOf(gfx),
                "colors", "", "artwork", "", "question", String.valueOf(SEEN + rank))));
        world.placeNpc(new NpcSpawn(npc, new MapPosition(TowerRoom.PORTALS.mapId(), cell), Orientation.SOUTH_EAST));
        world.addQuestion(new NpcQuestion(SEEN + rank, List.of(), List.of(OPEN + rank, LEAVE),
                Map.of(OPEN + rank, ItemConditions.parse("PO=%d,%d".formatted(SeasonItems.TEMPOTON, tokens))),
                List.of(new NpcQuestion.Redirect(ItemConditions.parse("Qf=" + quest), EMPTY + rank))));
        world.addQuestion(new NpcQuestion(EMPTY + rank, List.of(), List.of(LEAVE)));
        world.addAnswer(new NpcAnswer(OPEN + rank, List.of(new AnswerAction.StartQuest(quest),
                new AnswerAction.CompleteObjective(step), new AnswerAction.AskQuestion(EMPTY + rank))));
        world.addQuest(new Quest(quest, List.of(new QuestStep(step, List.of(FloorTrial.freeText(step)),
                new QuestReward(0, 0, List.of(new QuestReward.Item(gift, 1)), List.of())))));
    }

    String npcTexts() {
        return "N.d[%d] = {n: \"%s\", a: [3]};%n".formatted(CHESTS + rank, name);
    }

    String dialogTexts() {
        return """
                D.q[%d] = "Vous vous approchez du coffre. Derrière une fente du couvercle, vous devinez %s.\\nPrès de la \
                serrure, un nombre est gravé à côté d'un petit jeton : %d.";
                D.q[%d] = "Le coffre est vide.";
                D.a[%d] = "Ouvrir le coffre et récupérer le butin qu'il contient";
                """.formatted(SEEN + rank, sight, tokens, EMPTY + rank, OPEN + rank);
    }

    String questTexts() {
        return """
                Q.q[%d] = "%s";
                Q.s[%d] = {r: [null, null, [[%d, 1]], null, null, null], d: "Il s'ouvre à qui porte %d Tempotons, et n'en \
                prend aucun.", n: "%s"};
                Q.o[%d] = {p: ["Ouvrir le coffre de la salle des portails"], t: %d};
                """.formatted(QUESTS + rank, name, STEPS + rank, gift, tokens, name, STEPS + rank,
                ObjectiveType.FREE_TEXT.code());
    }
}
