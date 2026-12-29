package fr.emu129.temporis.parchomancy;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.scene.StepWatcher;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.plugin.api.PluginPlayers;

/** L'escalier du hall et la trappe du toit mènent droit au défi en cours, sans passer par les étages déjà vaincus. */
final class CurrentChallenge {

    /** Phrase des vidéos. */
    private static final String CARRIED = "La magie de ce lieu t'a automatiquement transporté vers ton défi actuel.";

    private final List<TowerFloor> floors;
    private final PluginPlayers players;
    private final TowerDoors doors;

    CurrentChallenge(List<TowerFloor> floors, PluginPlayers players, TowerDoors doors) {
        this.floors = floors;
        this.players = players;
        this.doors = doors;
    }

    /** Celui qui s'arrête sur une de ces cellules part pour son défi, s'il en a un. */
    StepWatcher from(List<MapPosition> ways) {
        Set<Integer> cells = Set.copyOf(ways.stream().map(MapPosition::cellId).toList());
        return (player, walked) -> {
            if (!cells.contains(walked.getLast())) {
                return Optional.empty();
            }
            Optional<TowerFloor> floor = of(player);
            floor.ifPresent(found -> players.tell(player, CARRIED));
            return floor.map(found -> found.room().entrance());
        };
    }

    /** Le premier étage qu'il n'a pas vaincu, ou le dernier vaincu si personne n'a encore ouvert le suivant. */
    Optional<TowerFloor> of(CharacterId player) {
        Set<Integer> finished = players.finishedQuests(player);
        TowerFloor last = null;
        for (TowerFloor floor : floors) {
            if (!finished.contains(floor.id())) {
                return doors.isOpen(floor.number()) ? Optional.of(floor) : Optional.ofNullable(last);
            }
            last = floor;
        }
        return Optional.ofNullable(last);
    }
}
