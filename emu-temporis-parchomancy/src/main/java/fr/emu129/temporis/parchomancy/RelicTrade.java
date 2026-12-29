package fr.emu129.temporis.parchomancy;

import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

import fr.emu129.domain.monster.DropCondition;
import fr.emu129.domain.monster.MonsterLoot;
import fr.emu129.domain.quest.ObjectiveType;
import fr.emu129.domain.quest.Quest;
import fr.emu129.domain.quest.QuestReward;
import fr.emu129.domain.quest.QuestStep;
import fr.emu129.plugin.api.PluginMonsters;
import fr.emu129.plugin.api.PluginSettings;
import fr.emu129.temporis.common.SeasonTable;

/**
 * « La galère du reliquaire » : les maîtres de donjon laissent des reliques, que le maître des clefs échange contre des jetons,
 * au pied de la tour. L'échange lui-même est écrit dans tower_dialogs.csv.
 */
final class RelicTrade {

    static final int QUEST = 20504;
    static final int RELIC = 20525;
    private static final int STEP = 205041;
    private static final int REWARD = 20;
    private static final int PARCHOTON = 20504;
    private static final int TEMPOTON = 20505;
    private static final double ALWAYS = 100;

    private RelicTrade() {
    }

    static Quest quest() {
        return new Quest(QUEST, List.of(new QuestStep(STEP, List.of(FloorTrial.freeText(STEP)), new QuestReward(0, 0,
                List.of(new QuestReward.Item(PARCHOTON, REWARD), new QuestReward.Item(TEMPOTON, REWARD)), List.of()))));
    }

    static void drop(PluginMonsters monsters, PluginSettings settings) {
        double percent = settings.decimal("relic-drop", ALWAYS);
        SeasonTable.read(RelicTrade.class, "relics.csv").forEach(row ->
                IntStream.range(0, Integer.parseInt(row.get("relics"))).forEach(copy -> monsters.addDrop(
                        Integer.parseInt(row.get("monster")),
                        new MonsterLoot.Drop(RELIC, percent, 0, 0, new DropCondition.None(), Set.of()))));
    }

    static String questTexts() {
        return """
                Q.q[%d] = "La galère du reliquaire";
                Q.s[%d] = {r: [null, null, [[%d, %d], [%d, %d]], null, null, null], \
                d: "Le maître des clefs, au pied de la Tour des Défis, échange des jetons contre des reliques de créatures \
                remarquables : celles qui règnent sur les donjons.", \
                n: "La galère du reliquaire"};
                Q.o[%d] = {p: ["Rapporter une relique au maître des clefs"], t: %d};
                """.formatted(QUEST, STEP, PARCHOTON, REWARD, TEMPOTON, REWARD, STEP, ObjectiveType.FREE_TEXT.code());
    }
}
