package fr.emu129.temporis.parchomancy;

import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.plugin.api.PluginPlayers;
import fr.emu129.temporis.common.SeasonProgress;

/** Où en est un joueur dans la Tour des défis, étage par étage. */
record TowerProgress(List<TowerFloor> floors, List<State> states) {

    /** Ce que le joueur sait d'un étage. Le client lit le rang de chaque état. */
    enum State {
        UNKNOWN, KEY_FOUND, FINISHED
    }

    static TowerProgress of(List<TowerFloor> floors, PluginPlayers players, CharacterId player) {
        List<Integer> started = List.copyOf(players.startedQuests(player));
        List<Integer> finished = List.copyOf(players.finishedQuests(player));
        return new TowerProgress(floors, floors.stream().map(floor -> finished.contains(floor.id()) ? State.FINISHED
                : started.contains(floor.id()) || players.carried(player, floor.id()) > 0 ? State.KEY_FOUND
                : State.UNKNOWN).toList());
    }

    List<SeasonProgress.Gauge> gauges() {
        return List.of(
                new SeasonProgress.Gauge("TR2_PROGRESS_KEYS", count(state -> state != State.UNKNOWN, floor -> true),
                        floors.size()),
                new SeasonProgress.Gauge("TR2_PROGRESS_FIGHTS", count(State.FINISHED::equals, TowerFloor::isFight),
                        (int) floors.stream().filter(TowerFloor::isFight).count()),
                new SeasonProgress.Gauge("TR2_PROGRESS_FLOORS", count(State.FINISHED::equals, floor -> true),
                        floors.size()));
    }

    private int count(Predicate<State> reached, Predicate<TowerFloor> counted) {
        int count = 0;
        for (int i = 0; i < floors.size(); i++) {
            if (counted.test(floors.get(i)) && reached.test(states.get(i))) {
                count++;
            }
        }
        return count;
    }

    /** Un chiffre par étage. */
    String encode() {
        return states.stream().map(state -> String.valueOf(state.ordinal())).collect(Collectors.joining());
    }
}
