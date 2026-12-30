package fr.emu129.temporis.parchomancy;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import fr.emu129.domain.item.ItemConditions;
import fr.emu129.domain.monster.DropCondition;
import fr.emu129.domain.monster.MonsterLoot;
import fr.emu129.domain.npc.AnswerAction;
import fr.emu129.domain.npc.NpcAnswer;
import fr.emu129.domain.npc.NpcQuestion;
import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.npc.NpcTemplate;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;
import fr.emu129.plugin.api.PluginMonsters;
import fr.emu129.plugin.api.PluginPlayers;
import fr.emu129.plugin.api.PluginSettings;
import fr.emu129.plugin.api.PluginWorld;
import fr.emu129.temporis.common.SeasonTable;

/**
 * La clé d'un étage, perdue quelque part dans le Monde des Douze. Chacun peut la trouver, une fois l'étage d'avant fini, tant que
 * personne n'a ouvert l'étage ; qui l'a perdue l'y retrouve.
 *
 * @param clue ce que le gardien de l'étage d'avant dit de sa cachette
 */
record HiddenKey(int floor, Hideout hideout, String clue) {

    /** Où elle attend. */
    sealed interface Hideout {

        /** « Au plus rapide » : dans un coffre. */
        record Chest(MapPosition place) implements Hideout {
        }

        /** « Au plus chanceux » : sur ces monstres. */
        record Monsters(List<Integer> ids) implements Hideout {
        }

        /** Dans la poche de Mord, qui ne s'en souvient plus. */
        record MordPocket() implements Hideout {
        }
    }

    /** Dans tower_dialogs.csv : les clés que Mord rend à qui les demande. */
    static final String ASKED = "{asked}";
    /** Le dessin des coffres du jeu qui sont des PNJ. */
    private static final int CHEST = 1083;
    private static final int CHESTS = 20700;
    private static final int LOCKED = 206000;
    private static final int OPEN = 206200;
    private static final int TAKE = 206300;
    private static final int EMPTY = 206700;
    private static final int LEAVE = 205102;
    /** Pour chaque joueur et chaque monstre vaincu, en pour cent. */
    private static final double DROP_PERCENT = 10;

    static Optional<HiddenKey> of(int floor) {
        return SeasonTable.read(HiddenKey.class, "tower_keys.csv").stream()
                .filter(row -> row.get("floor").equals(String.valueOf(floor))).findFirst().map(HiddenKey::of);
    }

    private static HiddenKey of(Map<String, String> row) {
        String where = row.get("where");
        Hideout hideout = switch (row.get("way")) {
            case "rapide" -> TowerFloor.pairs(where).map(place -> new Hideout.Chest(new MapPosition(place[0], place[1])))
                    .findFirst().orElseThrow();
            case "chanceux" -> new Hideout.Monsters(Arrays.stream(where.split(",")).map(Integer::parseInt).toList());
            case "mord" -> new Hideout.MordPocket();
            default -> throw new IllegalArgumentException("Unknown way to find a key: " + row);
        };
        return new HiddenKey(Integer.parseInt(row.get("floor")), hideout, row.get("clue"));
    }

    void install(PluginWorld world, TowerDoors doors) {
        switch (hideout) {
            case Hideout.Chest chest -> {
                giveBack(world);
                installChest(world, doors, chest.place());
            }
            case Hideout.MordPocket pocket -> giveBack(world);
            case Hideout.Monsters monsters -> {
                // Ils la laissent en tombant : voir drop.
            }
        }
    }

    private int key() {
        return TowerFloor.idOf(floor);
    }

    private ItemConditions deserved() {
        return ItemConditions.parse("Qf=%d&PO!%d".formatted(TowerFloor.idOf(floor - 1), key()));
    }

    private void giveBack(PluginWorld world) {
        world.addAnswer(new NpcAnswer(TAKE + floor, List.of(new AnswerAction.GiveItem(key(), 1),
                new AnswerAction.EndDialog())));
    }

    private void installChest(PluginWorld world, TowerDoors doors, MapPosition place) {
        world.addNpc(new NpcTemplate(CHESTS + floor, name(), CHEST, 100, 100, 0, NpcTemplate.DEFAULT_COLOR,
                NpcTemplate.DEFAULT_COLOR, NpcTemplate.DEFAULT_COLOR, "", NpcTemplate.NO_EXTRA_CLIP, 0, LOCKED + floor));
        world.placeNpc(new NpcSpawn(CHESTS + floor, place, Orientation.DEFAULT));
        world.addQuestion(LOCKED + floor, () -> new NpcQuestion(LOCKED + floor, List.of(), List.of(LEAVE), Map.of(),
                List.of(doors.isOpen(floor) ? new NpcQuestion.Redirect(ItemConditions.NONE, EMPTY + floor)
                        : new NpcQuestion.Redirect(deserved(), OPEN + floor))));
        world.addQuestion(EMPTY + floor, () -> new NpcQuestion(EMPTY + floor, List.of(), List.of(LEAVE), Map.of(), List.of(),
                List.of(), List.of(doors.finderOf(floor).orElse(""))));
        world.addQuestion(new NpcQuestion(OPEN + floor, List.of(), List.of(TAKE + floor), Map.of(TAKE + floor, deserved()),
                List.of()));
    }

    /** Ce qu'on peut demander à Mord, et à quelle condition. */
    Map<Integer, ItemConditions> asked(TowerDoors doors) {
        return hideout instanceof Hideout.MordPocket && !doors.isOpen(floor) ? Map.of(TAKE + floor, deserved()) : Map.of();
    }

    /** Les monstres de la zone la laissent à qui a fini l'étage d'avant, tant que l'étage est fermé. */
    void drop(PluginMonsters world, PluginSettings settings, PluginPlayers players, TowerDoors doors) {
        if (hideout instanceof Hideout.Monsters monsters) {
            double percent = settings.decimal("key-drop", DROP_PERCENT);
            DropCondition condition = new DropCondition.Deserved(player -> !doors.isOpen(floor)
                    && players.finishedQuests(player).contains(TowerFloor.idOf(floor - 1)));
            monsters.ids().forEach(monster -> world.addDrop(monster,
                    new MonsterLoot.Drop(key(), percent, 0, 0, condition, Set.of())));
        }
    }

    private static String name() {
        return "Coffre de la tour";
    }

    /** Ce que la fenêtre de la saison dit de sa cachette. */
    String windowText() {
        return clue + switch (hideout) {
            case Hideout.Chest chest -> " Au plus rapide !";
            case Hideout.Monsters monsters -> " Au plus chanceux !";
            case Hideout.MordPocket pocket -> "";
        };
    }

    String npcTexts() {
        return hideout instanceof Hideout.Chest ? "N.d[%d] = {n: \"%s\", a: [3]};%n".formatted(CHESTS + floor, name()) : "";
    }

    String dialogTexts() {
        return switch (hideout) {
            case Hideout.Monsters monsters -> "";
            case Hideout.MordPocket pocket -> "D.a[%d] = \"Lui demander s'il n'aurait pas une clé dans sa poche.\";%n"
                    .formatted(TAKE + floor);
            case Hideout.Chest chest -> """
                    D.q[%d] = "Coffre numéro %d. Il reste fermé : finis d'abord l'étage d'avant, ou regarde dans ton sac.";
                    D.q[%d] = "Coffre numéro %d. Il est vide : #1 a déjà remis cette clé à Kirdor, et l'étage est ouvert à tous.";
                    D.q[%d] = "Coffre numéro %d. Il s'ouvre tout seul à ton approche. Une clé brille au fond.";
                    D.a[%d] = "Prendre la clé.";
                    """.formatted(LOCKED + floor, floor, EMPTY + floor, floor, OPEN + floor, floor, TAKE + floor);
        };
    }
}
