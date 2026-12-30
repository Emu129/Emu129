package fr.emu129.temporis.parchomancy;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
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
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;
import fr.emu129.plugin.api.PluginMonsters;
import fr.emu129.plugin.api.PluginPlayers;
import fr.emu129.plugin.api.PluginSettings;
import fr.emu129.plugin.api.PluginWorld;
import fr.emu129.temporis.common.SeasonTable;

/**
 * Un étage ouvert de la Tour des défis. Sa quête, au même numéro que sa clé, garde l'avancée du joueur : commencée, l'étage
 * lui est ouvert ; terminée, il l'a vaincu.
 *
 * @param key  où sa clé est cachée ; vide si quelqu'un la donne
 * @param chest son coffre, qui s'ouvre à qui l'a vaincu ; vide s'il n'en a pas
 */
record TowerFloor(int number, String name, String says, FloorTrial trial, List<QuestReward.Item> reward,
                  Optional<HiddenKey> key, Optional<FloorChest> chest) {

    /** Réponse « Retourner à l'entrée », dans tower_dialogs.csv. */
    private static final int BACK_TO_THE_HALL = 205165;
    private static final String GIVEN_KEY = "Lazarus donne cette clé à qui a rencontré les habitants de la tour.";
    private static final String LOCKED = "Cet étage est fermé : personne n'a encore remis sa clé à Kirdor, dans le hall.";
    private static final String TOO_SOON = "Réussissez d'abord l'étage où vous êtes.";
    /** Ce que Kirdor dit dans les vidéos, là où il n'a rien à demander. */
    private static final String VISIT = "Ah, vous voilà ! Veillez à ne rien toucher, je vous laisse exceptionnellement "
            + "visiter cette pièce car vous en avez obtenu la clé, mais je vous ai à l'oeil.";
    private static final int PARCHOTON = 20504;
    /**
     * Ce que reçoit celui qui trouve une clé. Les vidéos montrent 2 000, sur des serveurs de milliers de joueurs : bien trop pour
     * un petit serveur, où le même joueur trouve presque toutes les clés.
     */
    private static final int KEY_REWARD = 100;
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
                HiddenKey.of(number), FloorChest.of(number));
    }

    /** Lit « 12:3,45:6 ». */
    static Stream<int[]> pairs(String text) {
        return Arrays.stream(text.split(",")).filter(pair -> !pair.isEmpty())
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

    /** Ce que Kirdor propose dans le hall : ouvrir l'étage à tous avec sa clé, puis y retourner tant qu'il n'est pas vaincu. */
    Map<Integer, ItemConditions> offers(boolean open) {
        Map<Integer, ItemConditions> offers = new LinkedHashMap<>();
        if (!open) {
            offers.put(OPEN + number, ItemConditions.parse("PO=" + id()));
        } else {
            offers.put(RETURN + number, ItemConditions.parse(number == 1 ? "Qf!" + id()
                    : "Qf=%d&Qf!%d".formatted(idOf(number - 1), id())));
        }
        return offers;
    }

    /** Pose dans la salle les champions qui y attendent. */
    void place(PluginMonsters monsters) {
        if (trial instanceof FloorTrial.Fight fight) {
            fight.stand().ifPresent(cell -> monsters.place(new MapPosition(room().mapId(), cell), fight.fight(number)));
        }
    }

    /** Vrai si ses champions attendent dans la salle : y entrer suffit alors à relever le défi. */
    boolean beginsOnArrival() {
        return trial instanceof FloorTrial.Fight fight && fight.stand().isPresent();
    }

    void install(PluginWorld world, PluginSettings settings, TowerDoors doors, PluginPlayers players) {
        AnswerAction.Teleport arrive = new AnswerAction.Teleport(room().entrance());
        world.addAnswer(new NpcAnswer(OPEN + number, opening(settings, doors)));
        world.addAnswer(new NpcAnswer(RETURN + number, List.of(arrive)));

        world.addNpc(TowerInhabitant.kirdor(GUARDIANS + number, CHALLENGE + number));
        world.placeNpc(new NpcSpawn(GUARDIANS + number, room().kirdor(), Orientation.SOUTH_WEST));
        FloorTrial.Steps steps = new FloorTrial.Steps(number, id(), CHALLENGE + number, ACCEPT + number, firstObjective(),
                DEFEATED + number, BACK_TO_THE_HALL);
        world.addQuestion(CHALLENGE + number, () -> new NpcQuestion(CHALLENGE + number, List.of(), trial.choices(steps, doors),
                Map.of(), List.of(new NpcQuestion.Redirect(ItemConditions.parse("Qf=" + id()), DEFEATED + number)), List.of(),
                trial.counted(number, doors)));
        world.addQuestion(new NpcQuestion(DEFEATED + number, List.of(), List.of(BACK_TO_THE_HALL)));
        trial.install(world, steps, doors);
        if (trial instanceof FloorWalk walk) {
            world.watchSteps(room().mapId(), walk.watch(steps, room(), players));
        }
        key.ifPresent(hidden -> hidden.install(world, doors));
        chest.ifPresent(found -> found.install(world, players, id()));
        world.addQuest(new Quest(id(), List.of(new QuestStep(step(), trial.objectives(firstObjective()),
                new QuestReward(0, 0, reward, List.of())))));
    }

    /** La clé remise, l'étage s'ouvre à tous. Celui qui l'a cherchée est récompensé ; la première est donnée. */
    private List<AnswerAction> opening(PluginSettings settings, TowerDoors doors) {
        List<AnswerAction> actions = new ArrayList<>(List.of(
                new AnswerAction.Pay(0, List.of(new DialogPassage.RequiredItem(id(), 1, true)), OptionalInt.empty(),
                        OptionalInt.empty()),
                new AnswerAction.Custom(finder -> doors.open(this, finder))));
        int reward = settings.integer("key-reward", KEY_REWARD);
        if (key.isPresent() && reward > 0) {
            actions.add(new AnswerAction.GiveItem(PARCHOTON, reward));
        }
        actions.add(new AnswerAction.Teleport(room().entrance()));
        return actions;
    }

    /** Celui qui a réussi l'étage d'avant peut descendre, une fois celui-ci ouvert par quelqu'un. */
    Optional<String> refusal(Set<Integer> finishedQuests, TowerDoors doors) {
        if (!doors.isOpen(number)) {
            return Optional.of(LOCKED);
        }
        return number == 1 || finishedQuests.contains(idOf(number - 1)) ? Optional.empty() : Optional.of(TOO_SOON);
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
                key.map(HiddenKey::windowText).orElse(GIVEN_KEY));
    }

    String npcTexts() {
        return "N.d[%d] = {n: \"%s\", a: [3]};%n".formatted(GUARDIANS + number, TowerInhabitant.KIRDOR)
                + key.map(HiddenKey::npcTexts).orElse("") + chest.map(FloorChest::npcTexts).orElse("");
    }

    String dialogTexts() {
        return """
                D.q[%d] = "%s";
                D.q[%d] = "%s";
                D.a[%d] = "Remettre la clé de l'étage %d.";
                D.a[%d] = "Retourner à l'étage %d.";
                """.formatted(CHALLENGE + number, greeting(), DEFEATED + number, VISIT,
                OPEN + number, number, RETURN + number,
                number)
                + acceptance() + trial.dialogTexts(number) + key.map(HiddenKey::dialogTexts).orElse("")
                + chest.map(FloorChest::dialogTexts).orElse("");
    }

    /** Une épreuve sans rien à accepter n'a pas de réponse. */
    private String acceptance() {
        return trial.acceptance().isEmpty() ? "" : "D.a[%d] = \"%s\";%n".formatted(ACCEPT + number, trial.acceptance());
    }

    private String greeting() {
        if (says.isEmpty()) {
            return VISIT;
        }
        String announced = name.endsWith(".") ? name : name + ".";
        return trial.speaksForItself() ? says : "Étage %d : %s %s".formatted(number, announced, says);
    }

    String questTexts() {
        String given = reward.stream().map(item -> "[%d, %d]".formatted(item.templateId(), item.quantity()))
                .collect(Collectors.joining(", "));
        return """
                Q.q[%d] = "Tour des défis : étage %d";
                Q.s[%d] = {r: [null, null, [%s], null, null, null], d: "%s", n: "%s"};
                """.formatted(id(), number, step(), given, trial.task(), name)
                + trial.objectiveTexts(firstObjective()) + chest.map(FloorChest::questTexts).orElse("");
    }
}
