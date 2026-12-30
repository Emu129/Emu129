package fr.emu129.temporis.parchomancy;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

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
import fr.emu129.plugin.api.PluginPlayers;
import fr.emu129.plugin.api.PluginWorld;
import fr.emu129.temporis.common.SeasonTable;

/** Le coffre d'un étage : il s'ouvre une fois, à qui en a réussi le défi. Une quête à lui seul retient qu'il est vide. */
record FloorChest(int floor, int cell, List<QuestReward.Item> loot) {

    /** Le coffre doré des vidéos, recoloré dans emu129-client. */
    private static final int GFX = 9911;
    private static final int CHESTS = 20750;
    private static final int QUESTS = 20650;
    private static final int CLOSED = 215100;
    private static final int READY = 215150;
    private static final int OPEN = 215200;
    private static final int WON = 215250;
    private static final int EMPTY = 215251;
    private static final int LEAVE = 215252;
    private static final int STEPS = 215300;
    private static final int OBJECTIVES = 215350;

    FloorChest {
        loot = List.copyOf(loot);
    }

    static Optional<FloorChest> of(int floor) {
        return SeasonTable.read(FloorChest.class, "tower_chests.csv").stream()
                .filter(row -> Integer.parseInt(row.get("floor")) == floor).findFirst()
                .map(row -> new FloorChest(floor, Integer.parseInt(row.get("cell")), TowerFloor.pairs(row.get("loot"))
                        .map(pair -> new QuestReward.Item(pair[0], pair[1])).toList()));
    }

    /** Ce que disent tous les coffres. */
    static void installAnswers(PluginWorld world) {
        world.addAnswer(new NpcAnswer(LEAVE, List.of(new AnswerAction.EndDialog())));
        world.addQuestion(new NpcQuestion(WON, List.of(), List.of(LEAVE)));
        world.addQuestion(new NpcQuestion(EMPTY, List.of(), List.of(LEAVE)));
    }

    static String sharedTexts() {
        return """
                D.q[%d] = "Vous avez triomphé du défi de cet étage, vous obtenez un butin en récompense !";
                D.q[%d] = "Le coffre est vide : vous avez déjà pris votre butin.";
                D.a[%d] = "S'éloigner.";
                """.formatted(WON, EMPTY, LEAVE);
    }

    int quest() {
        return QUESTS + floor;
    }

    /** @param floorQuest la quête de l'étage, qu'il faut avoir finie */
    void install(PluginWorld world, PluginPlayers players, int floorQuest) {
        int npc = CHESTS + floor;
        world.addNpc(TowerInhabitant.of(Map.of("id", String.valueOf(npc), "name", "Coffre", "gfx", String.valueOf(GFX),
                "colors", "", "artwork", "", "question", String.valueOf(CLOSED + floor))));
        world.placeNpc(new NpcSpawn(npc, new MapPosition(TowerRoom.ofFloor(floor).mapId(), cell), Orientation.SOUTH_EAST));
        world.veilNpc(npc, player -> !players.finishedQuests(player).contains(floorQuest));
        world.addQuestion(new NpcQuestion(CLOSED + floor, List.of(), List.of(LEAVE), Map.of(), List.of(
                new NpcQuestion.Redirect(ItemConditions.parse("Qf=" + quest()), EMPTY),
                new NpcQuestion.Redirect(ItemConditions.parse("Qf=" + floorQuest), READY + floor))));
        world.addQuestion(new NpcQuestion(READY + floor, List.of(), List.of(OPEN + floor, LEAVE)));
        world.addAnswer(new NpcAnswer(OPEN + floor, List.of(new AnswerAction.StartQuest(quest()),
                new AnswerAction.CompleteObjective(OBJECTIVES + floor), new AnswerAction.AskQuestion(WON))));
        world.addQuest(new Quest(quest(), List.of(new QuestStep(STEPS + floor,
                List.of(FloorTrial.freeText(OBJECTIVES + floor)), new QuestReward(0, 0, loot, List.of())))));
    }

    String npcTexts() {
        return "N.d[%d] = {n: \"Coffre\", a: [3]};%n".formatted(CHESTS + floor);
    }

    String dialogTexts() {
        return """
                D.q[%d] = "Ce coffre est fermé. Il ne s'ouvre qu'à ceux qui ont triomphé du défi de cet étage.";
                D.q[%d] = "Le verrou du coffre a sauté.";
                D.a[%d] = "Ouvrir le coffre.";
                """.formatted(CLOSED + floor, READY + floor, OPEN + floor);
    }

    String questTexts() {
        String gifts = loot.stream().map(gift -> "[%d, %d]".formatted(gift.templateId(), gift.quantity()))
                .collect(Collectors.joining(", "));
        return """
                Q.q[%d] = "Tour des défis : coffre de l'étage %d";
                Q.s[%d] = {r: [null, null, [%s], null, null, null], d: "Le défi de l'étage %d est relevé : \
                son coffre s'ouvre.", n: "Le butin de l'étage %d"};
                Q.o[%d] = {p: ["Ouvrir le coffre"], t: %d};
                """.formatted(quest(), floor, STEPS + floor, gifts, floor, floor, OBJECTIVES + floor,
                ObjectiveType.FREE_TEXT.code());
    }
}
