package fr.emu129.temporis.parchomancy;

import java.util.List;

import fr.emu129.domain.quest.QuestObjective;
import fr.emu129.domain.scene.StepWatcher;
import fr.emu129.plugin.api.PluginPlayers;
import fr.emu129.plugin.api.PluginWorld;

/** Une épreuve qui se joue en marchant dans la salle. Rien à accepter : elle commence au premier pas. */
sealed interface FloorWalk extends FloorTrial permits FloorCrossing, FloorSpelling {

    /** Suit les joueurs dans la salle. Celui qui a déjà réussi s'y promène sans rien craindre. */
    StepWatcher watch(Steps steps, TowerRoom room, PluginPlayers players);

    @Override
    default List<QuestObjective> objectives(int firstObjective) {
        return List.of(FloorTrial.freeText(firstObjective));
    }

    @Override
    default void install(PluginWorld world, Steps steps, TowerDoors doors) {
        // Rien à accepter : l'épreuve commence au premier pas.
    }

    @Override
    default List<Integer> choices(Steps steps, TowerDoors doors) {
        return List.of(steps.leave());
    }

    @Override
    default String acceptance() {
        return "";
    }

    @Override
    default String dialogTexts(int floor) {
        return "";
    }
}
