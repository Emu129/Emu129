package fr.emu129.domain.ai.action;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import fr.emu129.domain.ai.core.AiTurn;
import fr.emu129.domain.ai.core.MovementMap;
import fr.emu129.domain.fight.Fighter;

/**
 * Avant de passer la main, se place comme le challenge du combat le demande : sur une case où finir son tour, ou en
 * dépensant les PM qu'il doit encore. Ne fait rien sans challenge de déplacement.
 */
public final class SettleAction implements AiAction {

    @Override
    public boolean perform(AiTurn turn) {
        int owed = turn.owedMovementPoints();
        if (turn.over() || turn.movementPoints() <= 0 || turn.mayStopHere() && owed == 0) {
            return false;
        }
        MovementMap map = turn.movementMap();
        Optional<Integer> destination = owed > 0 ? longestWalk(turn, map) : nearestStop(turn, map);
        return destination.isPresent() && (!turn.escapeContact() || turn.moveTo(map, destination.get()));
    }

    private static Optional<Integer> nearestStop(AiTurn turn, MovementMap map) {
        return map.cells().stream().filter(cell -> cell != map.start()).filter(turn::mayStop)
                .min(Comparator.comparingInt(map::cost));
    }

    /** La marche qui dépense le plus de PM, en restant à peu près à la même distance des ennemis. */
    private static Optional<Integer> longestWalk(AiTurn turn, MovementMap map) {
        List<Fighter> enemies = turn.enemies();
        int current = distance(turn, map.start(), enemies);
        return map.cells().stream().filter(cell -> cell != map.start())
                .max(Comparator.comparingInt((Integer cell) -> map.cost(cell))
                        .thenComparingInt(cell -> -Math.abs(distance(turn, cell, enemies) - current)));
    }

    private static int distance(AiTurn turn, int cell, List<Fighter> enemies) {
        return MovementMap.nearest(turn.grid(), cell, enemies).orElse(0);
    }
}
