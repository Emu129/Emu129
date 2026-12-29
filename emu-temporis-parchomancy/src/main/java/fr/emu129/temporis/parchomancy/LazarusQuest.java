package fr.emu129.temporis.parchomancy;

import java.util.List;

import fr.emu129.domain.quest.ObjectiveType;
import fr.emu129.domain.quest.Quest;
import fr.emu129.domain.quest.QuestObjective;
import fr.emu129.domain.quest.QuestReward;
import fr.emu129.domain.quest.QuestStep;

/**
 * « La Tour des Défis », la quête qui suit toute la saison. Lazarus attend à Incarnam que le joueur finisse le donjon, puis dans
 * le hall de la tour, où il donne la première clé ; elle se termine avec le boss du dernier étage.
 */
final class LazarusQuest {

    static final int ID = 20501;
    private static final int DUNGEON = 205001;
    private static final int TOWER = 205002;
    private static final int DESCENT = 205003;
    private static final int LAZARUS_OUTSIDE = 20500;
    private static final int LAZARUS_INSIDE = 20501;
    private static final int MORD = 20504;
    private static final int KEY_OF_SYDRE = 20506;
    /** La dernière salle du donjon d'Incarnam, qu'on n'atteint qu'après le dernier combat. */
    private static final int DUNGEON_EXIT = 10364;
    private static final int EXPERIENCE = 100;

    private LazarusQuest() {
    }

    static Quest quest(List<TowerFloor> floors) {
        return new Quest(ID, List.of(
                new QuestStep(DUNGEON, List.of(QuestObjective.discover(DUNGEON, DUNGEON_EXIT),
                        backTo(DUNGEON + 100, LAZARUS_OUTSIDE)), reward(KEY_OF_SYDRE)),
                new QuestStep(TOWER, List.of(QuestObjective.talkTo(TOWER, MORD), backTo(TOWER + 100, LAZARUS_INSIDE)),
                        reward(floors.getFirst().id())),
                new QuestStep(DESCENT, List.of(QuestObjective.defeat(DESCENT, boss(floors), 1)),
                        new QuestReward(EXPERIENCE, 0, List.of(), List.of()))));
    }

    private static QuestObjective backTo(int id, int npc) {
        return new QuestObjective(id, ObjectiveType.RETURN_TO_NPC, npc, 0, 0, 1);
    }

    private static QuestReward reward(int item) {
        return new QuestReward(EXPERIENCE, 0, List.of(new QuestReward.Item(item, 1)), List.of());
    }

    private static int boss(List<TowerFloor> floors) {
        return floors.getLast().trial().champion().orElseThrow();
    }

    static String texts(List<TowerFloor> floors) {
        return """
                Q.q[%d] = "La Tour des Défis";
                Q.s[%d] = {r: [%d, null, [[%d, 1]], null, null, null], \
                d: "Lazarus veut savoir ce que vous valez avant de vous mener à la Tour des Défis.", \
                n: "Faire ses preuves"};
                Q.o[%d] = {x: 6, y: 5, p: ["Dernière salle du donjon d'Incarnam."], t: %d};
                Q.o[%d] = {p: [%d], t: %d};
                Q.s[%d] = {r: [%d, null, [[%d, 1]], null, null, null], \
                d: "Lazarus vous attend dans le hall de la Tour des Défis, en plaine de Cania.", \
                n: "Les habitants de la tour"};
                Q.o[%d] = {p: [%d], t: %d};
                Q.o[%d] = {p: [%d], t: %d};
                Q.s[%d] = {r: [%d, null, null, null, null, null], \
                d: "Quelque chose se cache tout au fond de la tour.", n: "Jusqu'au dernier étage"};
                Q.o[%d] = {p: [%d, 1], t: %d};
                """.formatted(ID, DUNGEON, EXPERIENCE, KEY_OF_SYDRE, DUNGEON, ObjectiveType.DISCOVER_MAP.code(),
                DUNGEON + 100, LAZARUS_OUTSIDE, ObjectiveType.RETURN_TO_NPC.code(),
                TOWER, EXPERIENCE, floors.getFirst().id(), TOWER, MORD, 1,
                TOWER + 100, LAZARUS_INSIDE, ObjectiveType.RETURN_TO_NPC.code(),
                DESCENT, EXPERIENCE, DESCENT, boss(floors), ObjectiveType.DEFEAT_IN_ONE_FIGHT.code());
    }
}
