package fr.emu129.temporis.parchomancy;

import java.time.Clock;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.ItemConditions;
import fr.emu129.domain.npc.AnswerAction;
import fr.emu129.domain.npc.DialogPassage;
import fr.emu129.domain.npc.NpcAnswer;
import fr.emu129.domain.npc.NpcQuestion;
import fr.emu129.domain.npc.NpcSpawn;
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
    static final MapPosition ENTRANCE = new MapPosition(TowerRoom.HALL.mapId(), 389);

    /** Le hall et les salles du dessus : les pages s'y lisent. */
    static final Set<Integer> ROOMS = Set.of(TowerRoom.HALL.mapId(), TowerRoom.STUDY.mapId(), TowerRoom.PORTALS.mapId());

    private static final String EVERY_FLOOR = "{floors}";

    private final List<TowerFloor> floors;
    private final SeasonItems items;
    private final LostPages pages = new LostPages(SpellScrolls.read());
    private final ParchotonTrades trades = new ParchotonTrades(SpellScrolls.read());
    private final RelicTrade relics = RelicTrade.read();
    private final List<TieredQuest> quests = TieredQuest.readAll();
    private final List<PortalChest> portalChests = PortalChest.readAll();
    private final List<CagedDragon> dragons = CagedDragon.readAll();
    private final LeverRiddle riddle = LeverRiddle.read();
    private final List<Map<String, String>> npcs = SeasonTable.read(ChallengeTower.class, "tower_npcs.csv");
    private final List<Map<String, String>> dialogs = SeasonTable.read(ChallengeTower.class, "tower_dialogs.csv");

    private ChallengeTower(List<TowerFloor> floors) {
        this.floors = floors;
        this.items = SeasonItems.read(floors);
    }

    static ChallengeTower read() {
        return new ChallengeTower(TowerFloor.readAll());
    }

    /** Les objets de la saison que les monstres laissent, en plus des pages. */
    void drop(PluginMonsters monsters, PluginSettings settings, PluginPlayers players, TowerDoors doors) {
        items.drop(monsters, settings);
        relics.drop(monsters, settings, players);
        riddle.drop(monsters, players);
        floors.forEach(floor -> floor.place(monsters));
        floors.forEach(floor -> floor.key().ifPresent(key -> key.drop(monsters, settings, players, doors)));
    }

    void install(PluginWorld world, PluginSettings settings, PluginPlayers players, TowerDoors doors,
                 ToIntFunction<CharacterId> knownSpells, Predicate<CharacterId> knowsTheHiddenSpell) {
        TowerMaps.install(world);
        items.install(world);
        pages.explain(world);
        Parchouette.install(world);
        trades.install(world, settings);
        npcs.forEach(row -> {
            if (!row.get("gfx").isEmpty()) {
                world.addNpc(TowerInhabitant.of(row));
            }
            world.placeNpc(new NpcSpawn(number(row, "id"), new MapPosition(number(row, "map"), number(row, "cell")),
                    Orientation.fromId(number(row, "orientation")).orElseThrow()));
        });
        Map<String, AnswerAction> services = new HashMap<>(Map.of("relics", relics.trade(players)));
        quests.forEach(quest -> {
            world.addQuest(quest.quest());
            services.put(quest.measure().name().toLowerCase(Locale.ROOT), quest.evaluate(players, switch (quest.measure()) {
                case MASTERY -> knownSpells;
                case ROUTINE -> players::level;
                case CRAFT -> players::jobLevels;
            }));
        });
        dialogs.forEach(row -> {
            if (row.get("kind").equals("q")) {
                world.addQuestion(number(row, "id"), () -> question(row, doors));
            } else {
                world.addAnswer(new NpcAnswer(number(row, "id"),
                        Arrays.stream(row.get("content").split(",")).flatMap(action -> services.containsKey(action)
                                ? Stream.of(services.get(action)) : actions(action)).toList()));
            }
        });
        SeasonTable.read(ChallengeTower.class, "tower_exits.csv").forEach(row -> world.addExit(new Teleporter(
                new MapPosition(number(row, "map"), number(row, "cell")),
                new MapPosition(number(row, "to_map"), number(row, "to_cell")))));
        world.addQuest(LazarusQuest.quest(floors));
        relics.install(world);
        PortalChest.installAnswers(world);
        portalChests.forEach(chest -> chest.install(world));
        dragons.forEach(dragon -> dragon.install(world, players));
        FloorChest.installAnswers(world);
        TowerRoom.join(world, TowerRoom.PORTALS, TowerRoom.STUDY);
        TowerRoom.join(world, TowerRoom.STUDY, TowerRoom.HALL);
        CurrentChallenge current = new CurrentChallenge(floors, players, doors);
        world.watchSteps(TowerRoom.HALL.mapId(),
                LeverRiddle.trapdoor(players, current.from(TowerRoom.HALL.waysDown())));
        riddle.install(world, players, Clock.systemDefaultZone(), floors.size(), knowsTheHiddenSpell);
        TowerRoom.reachRoof(world);
        world.watchSteps(TowerRoom.HATCH.mapId(), current.from(List.of(TowerRoom.HATCH)));
        floors.forEach(floor -> {
            TowerRoom above = floor.number() == 1 ? TowerRoom.HALL : TowerRoom.ofFloor(floor.number() - 1);
            TowerRoom.join(world, above, floor.room());
            above.waysDown().forEach(step -> world.guardExit(step, player ->
                    floor.refusal(players.finishedQuests(player), doors)));
            floor.install(world, settings, doors, players);
        });
    }

    private NpcQuestion question(Map<String, String> row, TowerDoors doors) {
        Map<Integer, ItemConditions> offered = new LinkedHashMap<>();
        for (String answer : row.get("content").split(",")) {
            if (answer.equals(EVERY_FLOOR)) {
                floors.forEach(floor -> offered.putAll(floor.offers(doors.isOpen(floor.number()))));
            } else if (answer.equals(HiddenKey.ASKED)) {
                floors.forEach(floor -> floor.key().ifPresent(key -> offered.putAll(key.asked(doors))));
            } else {
                offered.put(Integer.parseInt(answer), ItemConditions.parse(dialogs.stream()
                        .filter(other -> other.get("kind").equals("a") && other.get("id").equals(answer))
                        .map(other -> other.get("condition")).findFirst().orElseThrow()));
            }
        }
        List<NpcQuestion.Redirect> redirects = Stream.of(row.get("condition").split(","))
                .filter(redirect -> !redirect.isEmpty()).map(redirect -> redirect.split(">"))
                .map(parts -> new NpcQuestion.Redirect(ItemConditions.parse(relics.conditions(parts[0])),
                        Integer.parseInt(parts[1])))
                .toList();
        return new NpcQuestion(number(row, "id"), List.of(), List.copyOf(offered.keySet()), offered, redirects);
    }

    private Stream<AnswerAction> actions(String text) {
        String[] parts = text.split(":");
        return switch (parts[0]) {
            case "identify" -> pages.identify(parts[1]).stream();
            case "challenge" -> floors.get(Integer.parseInt(parts[1]) - 1).trial() instanceof FloorTrial.Fight fight
                    ? Stream.of(new AnswerAction.StartQuest(TowerFloor.idOf(Integer.parseInt(parts[1]))),
                            fight.start(Integer.parseInt(parts[1]))) : Stream.empty();
            case "adopt" -> Parchouette.adopt().stream();
            default -> Stream.of(action(text, parts));
        };
    }

    private static AnswerAction action(String text, String[] parts) {
        return switch (parts[0]) {
            case "quest" -> new AnswerAction.StartQuest(Integer.parseInt(parts[1]));
            case "item" -> new AnswerAction.GiveItem(Integer.parseInt(parts[1]),
                    parts.length > 2 ? Integer.parseInt(parts[2]) : 1);
            case "done" -> new AnswerAction.CompleteObjective(Integer.parseInt(parts[1]));
            case "pay" -> new AnswerAction.Pay(0, List.of(new DialogPassage.RequiredItem(Integer.parseInt(parts[1]),
                    Integer.parseInt(parts[2]), true)), OptionalInt.empty(), OptionalInt.of(Integer.parseInt(parts[3])));
            case "ask" -> new AnswerAction.AskQuestion(Integer.parseInt(parts[1]));
            case "teleport" -> new AnswerAction.Teleport(
                    new MapPosition(Integer.parseInt(parts[1]), Integer.parseInt(parts[2])));
            case "reset" -> new AnswerAction.Reset(AnswerAction.Reset.Kind.CHARACTERISTICS);
            case "end" -> new AnswerAction.EndDialog();
            default -> throw new IllegalArgumentException("Unknown dialog action: " + text);
        };
    }

    /** Qui entre dans la salle des champions a leur quête : elle compte ensuite pour toute son équipe. */
    void entered(PluginPlayers players, CharacterId player, int map) {
        floors.stream().filter(floor -> floor.room().mapId() == map && floor.beginsOnArrival())
                .forEach(floor -> players.startQuest(player, floor.id()));
    }

    TowerProgress progress(PluginPlayers players, TowerDoors doors, CharacterId player) {
        return TowerProgress.of(floors, players, doors, player);
    }

    /** Les textes de la tour, au format de ceux du jeu ; vide si ce fichier n'en a pas. */
    String texts(String file) {
        return switch (file) {
            case "items" -> items.texts() + relics.itemTexts() + Parchouette.itemText();
            case "lang" -> each(TowerFloor::windowTexts);
            case "npc" -> npcs.stream().filter(row -> !row.get("gfx").isEmpty())
                    .map(row -> "N.d[%s] = {n: \"%s\", a: [%s]};%n".formatted(row.get("id"), row.get("name"),
                            row.get("actions")))
                    .collect(Collectors.joining()) + chests(PortalChest::npcTexts)
                    + dragons.stream().map(CagedDragon::npcTexts).collect(Collectors.joining()) + each(TowerFloor::npcTexts);
            case "dialog" -> dialogs.stream()
                    .map(row -> "D.%s[%s] = \"%s\";%n".formatted(row.get("kind"), row.get("id"), row.get("text")))
                    .collect(Collectors.joining()) + PortalChest.sharedTexts() + chests(PortalChest::dialogTexts)
                    + FloorChest.sharedTexts()
                    + each(TowerFloor::dialogTexts);
            case "quests" -> LazarusQuest.texts(floors)
                    + quests.stream().map(TieredQuest::questTexts).collect(Collectors.joining()) + relics.questTexts()
                    + riddle.questTexts()
                    + chests(PortalChest::questTexts)
                    + Parchouette.questTexts() + each(TowerFloor::questTexts);
            default -> "";
        };
    }

    private String chests(Function<PortalChest, String> text) {
        return portalChests.stream().map(text).collect(Collectors.joining());
    }

    private String each(Function<TowerFloor, String> text) {
        return floors.stream().map(text).collect(Collectors.joining());
    }

    private static int number(Map<String, String> row, String column) {
        return Integer.parseInt(row.get(column));
    }
}
