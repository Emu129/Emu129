package fr.emu129.temporis.parchomancy;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import fr.emu129.domain.item.ItemConditions;
import fr.emu129.domain.npc.AnswerAction;
import fr.emu129.domain.npc.NpcAnswer;
import fr.emu129.domain.npc.NpcQuestion;
import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.npc.NpcTemplate;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;
import fr.emu129.plugin.api.PluginWorld;
import fr.emu129.temporis.common.SeasonTable;

/**
 * La clé d'un étage, dans un coffre caché quelque part dans le Monde des Douze. Chacun peut l'y prendre, une fois l'étage
 * d'avant fini, tant que personne n'a ouvert l'étage ; qui l'a perdue l'y retrouve.
 *
 * @param clue ce que le gardien de l'étage d'avant dit de sa cachette
 */
record HiddenKey(int floor, MapPosition place, String clue) {

    /** Le dessin des coffres du jeu qui sont des PNJ. */
    private static final int CHEST = 1083;
    private static final int CHESTS = 20700;
    private static final int LOCKED = 206000;
    private static final int OPEN = 206200;
    private static final int TAKE = 206300;
    private static final int EMPTY = 206700;
    private static final int LEAVE = 205102;

    static Optional<HiddenKey> of(int floor) {
        return SeasonTable.read(HiddenKey.class, "tower_keys.csv").stream()
                .filter(row -> row.get("floor").equals(String.valueOf(floor))).findFirst().map(HiddenKey::of);
    }

    private static HiddenKey of(Map<String, String> row) {
        return new HiddenKey(Integer.parseInt(row.get("floor")), new MapPosition(Integer.parseInt(row.get("map")),
                Integer.parseInt(row.get("cell"))), row.get("clue"));
    }

    void install(PluginWorld world, TowerDoors doors) {
        int key = TowerFloor.idOf(floor);
        ItemConditions deserved = ItemConditions.parse("Qf=%d&PO!%d".formatted(TowerFloor.idOf(floor - 1), key));
        world.addNpc(new NpcTemplate(CHESTS + floor, name(), CHEST, 100, 100, 0, NpcTemplate.DEFAULT_COLOR,
                NpcTemplate.DEFAULT_COLOR, NpcTemplate.DEFAULT_COLOR, "", NpcTemplate.NO_EXTRA_CLIP, 0, LOCKED + floor));
        world.placeNpc(new NpcSpawn(CHESTS + floor, place, Orientation.DEFAULT));
        world.addQuestion(LOCKED + floor, () -> new NpcQuestion(LOCKED + floor, List.of(), List.of(LEAVE), Map.of(),
                List.of(doors.isOpen(floor) ? new NpcQuestion.Redirect(ItemConditions.NONE, EMPTY + floor)
                        : new NpcQuestion.Redirect(deserved, OPEN + floor))));
        world.addQuestion(EMPTY + floor, () -> new NpcQuestion(EMPTY + floor, List.of(), List.of(LEAVE), Map.of(), List.of(),
                List.of(), List.of(doors.finderOf(floor).orElse(""))));
        world.addQuestion(new NpcQuestion(OPEN + floor, List.of(), List.of(TAKE + floor), Map.of(TAKE + floor, deserved),
                List.of()));
        world.addAnswer(new NpcAnswer(TAKE + floor, List.of(new AnswerAction.GiveItem(key, 1),
                new AnswerAction.EndDialog())));
    }

    private static String name() {
        return "Coffre de la tour";
    }

    String npcTexts() {
        return "N.d[%d] = {n: \"%s\", a: [3]};%n".formatted(CHESTS + floor, name());
    }

    String dialogTexts() {
        return """
                D.q[%d] = "Coffre numéro %d. Il reste fermé : finis d'abord l'étage d'avant, ou regarde dans ton sac.";
                D.q[%d] = "Coffre numéro %d. Il est vide : #1 a déjà remis cette clé à Kirdor, et l'étage est ouvert à tous.";
                D.q[%d] = "Coffre numéro %d. Il s'ouvre tout seul à ton approche. Une clé brille au fond.";
                D.a[%d] = "Prendre la clé.";
                """.formatted(LOCKED + floor, floor, EMPTY + floor, floor, OPEN + floor, floor, TAKE + floor);
    }
}
