package fr.emu129.temporis.parchomancy;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.ItemConditions;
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
import fr.emu129.domain.scene.Teleporter;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;
import fr.emu129.plugin.api.PluginMonsters;
import fr.emu129.plugin.api.PluginPlayers;
import fr.emu129.plugin.api.PluginSettings;
import fr.emu129.plugin.api.PluginWorld;
import fr.emu129.temporis.common.SeasonTable;

/**
 * La Tour des défis : son hall, ses habitants et leurs dialogues, la quête de Lazarus et les étages déjà ouverts. Tout
 * vient des tables tower_*.csv.
 */
final class ChallengeTower {

    /** Où arrive celui qui entre dans la tour. */
    static final MapPosition HALL = new MapPosition(10937, 325);

    /** Le hall et les salles qui y mènent : les pages s'y lisent. */
    static final Set<Integer> ROOMS = Set.of(HALL.mapId(), 10938, 10941);

    /** La quête de Lazarus : qui l'a terminée sait se servir des parchemins. */
    static final int INTRODUCTION = 20501;
    private static final int INTRODUCTION_STEP = 205001;
    private static final int LAZARUS = 20501;
    private static final int KEY_MASTER = 20503;
    private static final int MORD = 20504;
    private static final int INTRODUCTION_EXPERIENCE = 100;
    /** Tout ce que vend le Marchand de Dofus. */
    private static final String EVERY_TRADE = "{trades}";
    /** Toutes les pâtées d'Ellie Nyage. */
    private static final String EVERY_FOOD = "{foods}";
    private static final String EVERY_FLOOR = "{floors}";

    private final List<TowerFloor> floors;
    private final SeasonItems items;
    private final LostPages pages = new LostPages(SpellScrolls.read());
    private final ParchotonTrades trades = new ParchotonTrades(SpellScrolls.read());
    private final List<Map<String, String>> npcs = SeasonTable.read(ChallengeTower.class, "tower_npcs.csv");
    private final List<Map<String, String>> dialogs = SeasonTable.read(ChallengeTower.class, "tower_dialogs.csv");

    private ChallengeTower(List<TowerFloor> floors) {
        this.floors = floors;
        this.items = SeasonItems.read(floors);
    }

    static ChallengeTower read() {
        return new ChallengeTower(TowerFloor.readOpen());
    }

    /** Les objets de la saison que les monstres laissent, en plus des pages. */
    void drop(PluginMonsters monsters, PluginSettings settings) {
        items.drop(monsters, settings);
    }

    void install(PluginWorld world, PluginSettings settings) {
        TowerMaps.install(world);
        items.install(world);
        pages.explain(world);
        Parchouette.install(world);
        trades.install(world, settings);
        npcs.forEach(row -> {
            if (!row.get("gfx").isEmpty()) {
                world.addNpc(new NpcTemplate(number(row, "id"), row.get("name"), number(row, "gfx"), 100, 100, 0,
                        NpcTemplate.DEFAULT_COLOR, NpcTemplate.DEFAULT_COLOR, NpcTemplate.DEFAULT_COLOR, "",
                        NpcTemplate.NO_EXTRA_CLIP, 0, number(row, "question")));
            }
            world.placeNpc(new NpcSpawn(number(row, "id"), new MapPosition(number(row, "map"), number(row, "cell")),
                    Orientation.fromId(number(row, "orientation")).orElseThrow()));
        });
        dialogs.forEach(row -> {
            if (row.get("kind").equals("q")) {
                world.addQuestion(question(row));
            } else {
                world.addAnswer(new NpcAnswer(number(row, "id"),
                        Arrays.stream(row.get("content").split(",")).flatMap(this::actions).toList()));
            }
        });
        SeasonTable.read(ChallengeTower.class, "tower_exits.csv").forEach(row -> world.addExit(new Teleporter(
                new MapPosition(number(row, "map"), number(row, "cell")),
                new MapPosition(number(row, "to_map"), number(row, "to_cell")))));
        world.addQuest(introduction());
        floors.forEach(floor -> floor.install(world));
    }

    private NpcQuestion question(Map<String, String> row) {
        Map<Integer, ItemConditions> offered = new LinkedHashMap<>();
        for (String answer : row.get("content").split(",")) {
            if (answer.equals(EVERY_FLOOR)) {
                floors.forEach(floor -> offered.putAll(floor.offers()));
            } else if (answer.equals(EVERY_TRADE)) {
                offered.putAll(trades.offers(ParchotonTrades.Seller.DOFUS));
            } else if (answer.equals(EVERY_FOOD)) {
                offered.putAll(trades.offers(ParchotonTrades.Seller.FOOD));
            } else {
                offered.put(Integer.parseInt(answer), ItemConditions.parse(dialogs.stream()
                        .filter(other -> other.get("kind").equals("a") && other.get("id").equals(answer))
                        .map(other -> other.get("condition")).findFirst().orElseThrow()));
            }
        }
        List<NpcQuestion.Redirect> redirects = Stream.of(row.get("condition").split(","))
                .filter(redirect -> !redirect.isEmpty()).map(redirect -> redirect.split(">"))
                .map(parts -> new NpcQuestion.Redirect(ItemConditions.parse(parts[0]), Integer.parseInt(parts[1])))
                .toList();
        return new NpcQuestion(number(row, "id"), List.of(), List.copyOf(offered.keySet()), offered, redirects);
    }

    private Stream<AnswerAction> actions(String text) {
        String[] parts = text.split(":");
        return switch (parts[0]) {
            case "identify" -> pages.identify(parts[1]).stream();
            case "adopt" -> Parchouette.adopt().stream();
            default -> Stream.of(action(text, parts));
        };
    }

    private static AnswerAction action(String text, String[] parts) {
        return switch (parts[0]) {
            case "quest" -> new AnswerAction.StartQuest(Integer.parseInt(parts[1]));
            case "item" -> new AnswerAction.GiveItem(Integer.parseInt(parts[1]), 1);
            case "pay" -> new AnswerAction.Pay(0, List.of(new DialogPassage.RequiredItem(Integer.parseInt(parts[1]),
                    Integer.parseInt(parts[2]), true)), OptionalInt.empty(), OptionalInt.of(Integer.parseInt(parts[3])));
            case "ask" -> new AnswerAction.AskQuestion(Integer.parseInt(parts[1]));
            case "teleport" -> new AnswerAction.Teleport(
                    new MapPosition(Integer.parseInt(parts[1]), Integer.parseInt(parts[2])));
            case "incarnam" -> new AnswerAction.GoToClassStatue(AnswerAction.GoToClassStatue.Place.INCARNAM);
            case "reset" -> new AnswerAction.Reset(AnswerAction.Reset.Kind.CHARACTERISTICS);
            case "end" -> new AnswerAction.EndDialog();
            default -> throw new IllegalArgumentException("Unknown dialog action: " + text);
        };
    }

    private Quest introduction() {
        return new Quest(INTRODUCTION, List.of(new QuestStep(INTRODUCTION_STEP, List.of(
                QuestObjective.talkTo(INTRODUCTION_STEP, MORD), QuestObjective.talkTo(INTRODUCTION_STEP + 1, KEY_MASTER),
                new QuestObjective(INTRODUCTION_STEP + 2, ObjectiveType.RETURN_TO_NPC, LAZARUS, 0, 0, 1)),
                new QuestReward(INTRODUCTION_EXPERIENCE, 0, List.of(new QuestReward.Item(firstKey(), 1)), List.of()))));
    }

    private int firstKey() {
        return floors.getFirst().id();
    }

    TowerProgress progress(PluginPlayers players, CharacterId player) {
        return TowerProgress.of(floors, players, player);
    }

    /** Les textes de la tour, au format de ceux du jeu ; vide si ce fichier n'en a pas. */
    String texts(String file) {
        return switch (file) {
            case "items" -> items.texts() + Parchouette.itemText();
            case "lang" -> each(TowerFloor::windowTexts);
            case "npc" -> npcs.stream().filter(row -> !row.get("gfx").isEmpty())
                    .map(row -> "N.d[%s] = {n: \"%s\", a: [%s]};%n".formatted(row.get("id"), row.get("name"),
                            row.get("actions")))
                    .collect(Collectors.joining()) + each(TowerFloor::npcTexts);
            case "dialog" -> dialogs.stream()
                    .map(row -> "D.%s[%s] = \"%s\";%n".formatted(row.get("kind"), row.get("id"), row.get("text")))
                    .collect(Collectors.joining()) + trades.dialogTexts() + each(TowerFloor::dialogTexts);
            case "quests" -> """
                    Q.q[%d] = "La Tour des défis";
                    Q.s[%d] = {r: [%d, null, [[%d, 1]], null, null, null], d: "%s", n: "Les gardiens du savoir"};
                    Q.o[%d] = {p: [%d], t: 1};
                    Q.o[%d] = {p: [%d], t: 1};
                    Q.o[%d] = {p: [%d], t: 9};
                    """.formatted(INTRODUCTION, INTRODUCTION_STEP, INTRODUCTION_EXPERIENCE, firstKey(),
                    "Lazarus veut que tu rencontres ceux qui font vivre la tour.", INTRODUCTION_STEP, MORD,
                    INTRODUCTION_STEP + 1, KEY_MASTER, INTRODUCTION_STEP + 2, LAZARUS) + Parchouette.questTexts()
                    + each(TowerFloor::questTexts);
            default -> "";
        };
    }

    private String each(Function<TowerFloor, String> text) {
        return floors.stream().map(text).collect(Collectors.joining());
    }

    private static int number(Map<String, String> row, String column) {
        return Integer.parseInt(row.get(column));
    }
}
