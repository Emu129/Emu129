package fr.emu129.temporis.parchomancy;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import fr.emu129.domain.item.ItemConditions;
import fr.emu129.domain.npc.AnswerAction;
import fr.emu129.domain.npc.DialogPassage;
import fr.emu129.domain.npc.NpcAnswer;
import fr.emu129.domain.npc.NpcQuestion;
import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.quest.Quest;
import fr.emu129.domain.quest.QuestReward;
import fr.emu129.domain.quest.QuestStep;
import fr.emu129.domain.world.Orientation;
import fr.emu129.plugin.api.PluginWorld;
import fr.emu129.temporis.common.SeasonTable;

/**
 * Un étage ouvert de la Tour des défis. Sa quête, au même numéro que sa clé, garde l'avancée du joueur : commencée, l'étage
 * lui est ouvert ; terminée, il l'a vaincu.
 *
 * @param key  où sa clé est cachée ; vide si quelqu'un la donne
 * @param clue où chercher la clé de l'étage suivant ; vide s'il n'est pas encore ouvert
 */
record TowerFloor(int number, String name, String says, FloorTrial trial, List<QuestReward.Item> reward,
                  Optional<HiddenKey> key, String clue) {

    /** Réponse « Retourner à l'entrée », dans tower_dialogs.csv. */
    private static final int BACK_TO_THE_HALL = 205165;
    private static final String GIVEN_KEY = "Lazarus donne cette clé à qui a rencontré les habitants de la tour.";
    private static final int KEYS = 20530;
    private static final int GUARDIANS = 20600;
    private static final int OPEN = 205200;
    private static final int RETURN = 205300;
    private static final int CHALLENGE = 205400;
    private static final int DEFEATED = 205500;
    private static final int ACCEPT = 205600;
    private static final int OBJECTIVES_PER_FLOOR = 10;

    TowerFloor {
        reward = List.copyOf(reward);
    }

    static List<TowerFloor> readAll() {
        return SeasonTable.read(TowerFloor.class, "tower_floors.csv").stream().map(TowerFloor::of).toList();
    }

    private static TowerFloor of(Map<String, String> row) {
        int number = Integer.parseInt(row.get("floor"));
        return new TowerFloor(number, row.get("name"), row.get("says"), FloorTrial.of(row),
                pairs(row.get("reward")).map(pair -> new QuestReward.Item(pair[0], pair[1])).toList(),
                HiddenKey.of(number), HiddenKey.of(number + 1).map(HiddenKey::clue).orElse(""));
    }

    /** Lit « 12:3,45:6 ». */
    static Stream<int[]> pairs(String text) {
        return Arrays.stream(text.split(","))
                .map(pair -> Arrays.stream(pair.split(":")).mapToInt(Integer::parseInt).toArray());
    }

    /** Numéro de sa clé et de sa quête. */
    int id() {
        return idOf(number);
    }

    static int idOf(int floor) {
        return KEYS + floor;
    }

    TowerRoom room() {
        return TowerRoom.ofFloor(number);
    }

    /** Ce que Kirdor propose dans le hall : ouvrir l'étage avec sa clé, puis y retourner tant qu'il n'est pas vaincu. */
    Map<Integer, ItemConditions> offers() {
        Map<Integer, ItemConditions> offers = new LinkedHashMap<>();
        offers.put(OPEN + number, ItemConditions.parse("PO=%1$d&Qa!%1$d&Qf!%1$d".formatted(id())));
        offers.put(RETURN + number, ItemConditions.parse("Qa=" + id()));
        return offers;
    }

    void install(PluginWorld world) {
        AnswerAction.Teleport arrive = new AnswerAction.Teleport(room().entrance());
        world.addAnswer(new NpcAnswer(OPEN + number, List.of(
                new AnswerAction.Pay(0, List.of(new DialogPassage.RequiredItem(id(), 1, true)), OptionalInt.empty(),
                        OptionalInt.empty()),
                new AnswerAction.StartQuest(id()), arrive)));
        world.addAnswer(new NpcAnswer(RETURN + number, List.of(arrive)));

        world.addNpc(TowerInhabitant.kirdor(GUARDIANS + number, CHALLENGE + number));
        world.placeNpc(new NpcSpawn(GUARDIANS + number, room().kirdor(), Orientation.SOUTH_WEST));
        world.addQuestion(new NpcQuestion(CHALLENGE + number, List.of(), List.of(ACCEPT + number, BACK_TO_THE_HALL), Map.of(),
                List.of(new NpcQuestion.Redirect(ItemConditions.parse("Qf=" + id()), DEFEATED + number))));
        world.addQuestion(new NpcQuestion(DEFEATED + number, List.of(), List.of(BACK_TO_THE_HALL)));
        trial.install(world, new FloorTrial.Steps(number, ACCEPT + number, firstObjective(), DEFEATED + number,
                BACK_TO_THE_HALL));
        key.ifPresent(hidden -> hidden.install(world));
        world.addQuest(new Quest(id(), List.of(new QuestStep(step(), trial.objectives(firstObjective()),
                new QuestReward(0, 0, reward, List.of())))));
    }

    private int step() {
        return OPEN + number;
    }

    private int firstObjective() {
        return step() * OBJECTIVES_PER_FLOOR;
    }

    boolean isFight() {
        return trial instanceof FloorTrial.Fight;
    }

    /**
     * Ce que la fenêtre de la saison montre de l'étage : son nom, le monstre qui l'illustre (0 : Kirdor), le dessin de
     * Kirdor, et où trouver la clé.
     */
    String windowTexts() {
        return "TR2_FLOOR_%d = \"%s|%d|%d|%s\";%n".formatted(number, name, trial.champion().orElse(0), TowerInhabitant.KIRDOR_GFX,
                key.map(HiddenKey::clue).orElse(GIVEN_KEY));
    }

    String npcTexts() {
        return "N.d[%d] = {n: \"%s\", a: [3]};%n".formatted(GUARDIANS + number, TowerInhabitant.KIRDOR)
                + key.map(HiddenKey::npcTexts).orElse("");
    }

    String dialogTexts() {
        return """
                D.q[%d] = "Étage %d : %s. %s";
                D.q[%d] = "Ah, vous voilà ! Veillez à ne rien toucher, je vous laisse exceptionnellement \
                visiter cette pièce car vous en avez obtenu la clé, mais je vous ai à l'oeil. %s";
                D.a[%d] = "Ouvrir l'étage %d avec sa clé.";
                D.a[%d] = "Retourner à l'étage %d.";
                D.a[%d] = "%s";
                """.formatted(CHALLENGE + number, number, name, says, DEFEATED + number,
                clue, OPEN + number, number, RETURN + number,
                number, ACCEPT + number, trial.acceptance())
                + trial.dialogTexts(number) + key.map(HiddenKey::dialogTexts).orElse("");
    }

    String questTexts() {
        String given = reward.stream().map(item -> "[%d, %d]".formatted(item.templateId(), item.quantity()))
                .collect(Collectors.joining(", "));
        return """
                Q.q[%d] = "Tour des défis : étage %d";
                Q.s[%d] = {r: [null, null, [%s], null, null, null], d: "%s", n: "%s"};
                """.formatted(id(), number, step(), given, trial.task(), name)
                + trial.objectiveTexts(firstObjective());
    }
}
