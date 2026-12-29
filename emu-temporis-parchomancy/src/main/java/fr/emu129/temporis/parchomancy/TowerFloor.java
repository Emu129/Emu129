package fr.emu129.temporis.parchomancy;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import fr.emu129.domain.item.ItemConditions;
import fr.emu129.domain.monster.SummonedMonster;
import fr.emu129.domain.npc.AnswerAction;
import fr.emu129.domain.npc.DialogPassage;
import fr.emu129.domain.npc.NpcAnswer;
import fr.emu129.domain.npc.NpcQuestion;
import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.npc.NpcTemplate;
import fr.emu129.domain.quest.ObjectiveType;
import fr.emu129.domain.quest.Quest;
import fr.emu129.domain.quest.QuestObjective;
import fr.emu129.domain.quest.QuestReward;
import fr.emu129.domain.quest.QuestStep;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;
import fr.emu129.plugin.api.PluginWorld;
import fr.emu129.temporis.common.SeasonTable;

/**
 * Un étage ouvert de la Tour des défis. Sa quête, au même numéro que sa clé, garde l'avancée du joueur : commencée, l'étage
 * lui est ouvert ; terminée, il l'a vaincu.
 *
 * @param arrival  où arrive le joueur
 * @param guardian où se tient le gardien, qui lance le combat et fait remonter
 * @param gfx      dessin du gardien
 */
record TowerFloor(int number, String name, MapPosition arrival, MapPosition guardian, int gfx,
                  List<SummonedMonster> monsters, List<QuestReward.Item> reward) {

    /** Réponse « remonter au hall », dans tower_dialogs.csv. */
    private static final int BACK_TO_THE_HALL = 205165;
    private static final int KEYS = 20530;
    private static final int GUARDIANS = 20600;
    private static final int OPEN = 205200;
    private static final int RETURN = 205300;
    private static final int CHALLENGE = 205400;
    private static final int DEFEATED = 205500;
    private static final int FIGHT = 205600;
    private static final int OBJECTIVES_PER_FLOOR = 10;

    TowerFloor {
        monsters = List.copyOf(monsters);
        reward = List.copyOf(reward);
    }

    /** Les étages qui ont déjà une carte. */
    static List<TowerFloor> readOpen() {
        return SeasonTable.read(TowerFloor.class, "tower_floors.csv").stream()
                .filter(row -> !row.get("map").isEmpty()).map(TowerFloor::of).toList();
    }

    private static TowerFloor of(Map<String, String> row) {
        int map = Integer.parseInt(row.get("map"));
        return new TowerFloor(Integer.parseInt(row.get("floor")), row.get("name"),
                new MapPosition(map, Integer.parseInt(row.get("arrival"))),
                new MapPosition(map, Integer.parseInt(row.get("guardian"))), Integer.parseInt(row.get("gfx")),
                pairs(row.get("monsters")).map(pair -> new SummonedMonster(pair[0], pair[1])).toList(),
                pairs(row.get("reward")).map(pair -> new QuestReward.Item(pair[0], pair[1])).toList());
    }

    private static Stream<int[]> pairs(String text) {
        return Arrays.stream(text.split(","))
                .map(pair -> Arrays.stream(pair.split(":")).mapToInt(Integer::parseInt).toArray());
    }

    /** Numéro de sa clé et de sa quête. */
    int id() {
        return idOf(number);
    }

    /** Le même numéro pour un étage qui n'est pas encore ouvert. */
    static int idOf(int floor) {
        return KEYS + floor;
    }

    /** Ce que propose le Maître des Clés : ouvrir l'étage avec sa clé, puis y retourner. */
    Map<Integer, ItemConditions> offers() {
        Map<Integer, ItemConditions> offers = new LinkedHashMap<>();
        offers.put(OPEN + number, ItemConditions.parse("PO=%1$d&Qa!%1$d&Qf!%1$d".formatted(id())));
        offers.put(RETURN + number, ItemConditions.parse("Qa=%1$d|Qf=%1$d".formatted(id())));
        return offers;
    }

    void install(PluginWorld world) {
        AnswerAction.Teleport arrive = new AnswerAction.Teleport(arrival);
        world.addAnswer(new NpcAnswer(OPEN + number, List.of(
                new AnswerAction.Pay(0, List.of(new DialogPassage.RequiredItem(id(), 1, true)), OptionalInt.empty(),
                        OptionalInt.empty()),
                new AnswerAction.StartQuest(id()), arrive)));
        world.addAnswer(new NpcAnswer(RETURN + number, List.of(arrive)));

        world.addNpc(new NpcTemplate(GUARDIANS + number, "Gardien de l'étage " + number, gfx, 100, 100, 0,
                NpcTemplate.DEFAULT_COLOR, NpcTemplate.DEFAULT_COLOR, NpcTemplate.DEFAULT_COLOR, "",
                NpcTemplate.NO_EXTRA_CLIP, 0, CHALLENGE + number));
        world.placeNpc(new NpcSpawn(GUARDIANS + number, guardian, Orientation.DEFAULT));
        world.addQuestion(new NpcQuestion(CHALLENGE + number, List.of(), List.of(FIGHT + number, BACK_TO_THE_HALL), Map.of(),
                List.of(new NpcQuestion.Redirect(ItemConditions.parse("Qf=" + id()), DEFEATED + number))));
        world.addQuestion(new NpcQuestion(DEFEATED + number, List.of(), List.of(BACK_TO_THE_HALL)));
        world.addAnswer(new NpcAnswer(FIGHT + number, List.of(new AnswerAction.StartFight(monsters))));
        world.addQuest(new Quest(id(), List.of(new QuestStep(step(), objectives(),
                new QuestReward(0, 0, reward, List.of())))));
    }

    private int step() {
        return OPEN + number;
    }

    private List<QuestObjective> objectives() {
        int first = (OPEN + number) * OBJECTIVES_PER_FLOOR;
        List<Map.Entry<Integer, Long>> counted = List.copyOf(monsters.stream().collect(Collectors.groupingBy(
                SummonedMonster::monsterId, LinkedHashMap::new, Collectors.counting())).entrySet());
        return counted.stream().map(kind -> QuestObjective.defeat(first + counted.indexOf(kind), kind.getKey(),
                kind.getValue().intValue())).toList();
    }

    String npcTexts() {
        return "N.d[%d] = {n: \"Gardien de l'étage %d\", a: [3]};%n".formatted(GUARDIANS + number, number);
    }

    String dialogTexts() {
        return """
                D.q[%d] = "Étage %d : %s. Vaincs mes champions, et l'étage est à toi.";
                D.q[%d] = "Tu as déjà vaincu cet étage. Garde tes forces pour les suivants.";
                D.a[%d] = "Ouvrir l'étage %d avec sa clé.";
                D.a[%d] = "Retourner à l'étage %d.";
                D.a[%d] = "Je relève le défi !";
                """.formatted(CHALLENGE + number, number, name, DEFEATED + number, OPEN + number, number, RETURN + number,
                number, FIGHT + number);
    }

    String questTexts() {
        String given = reward.stream().map(item -> "[%d, %d]".formatted(item.templateId(), item.quantity()))
                .collect(Collectors.joining(", "));
        return """
                Q.q[%d] = "Tour des défis : étage %d";
                Q.s[%d] = {r: [null, null, [%s], null, null, null], d: "Vaincre les champions de l'étage.", n: "%s"};
                """.formatted(id(), number, step(), given, name)
                + objectives().stream().map(objective -> "Q.o[%d] = {p: [%d, %d], t: %d};%n".formatted(objective.id(),
                objective.monsterId(), objective.quantity(), ObjectiveType.DEFEAT_IN_ONE_FIGHT.code()))
                .collect(Collectors.joining());
    }
}
