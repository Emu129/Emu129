package fr.emu129.domain.ai.action;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import fr.emu129.domain.ai.core.AiTurn;
import fr.emu129.domain.ai.core.MovementMap;
import fr.emu129.domain.fight.Fighter;

/**
 * S'éloigne des ennemis avec ses PM : vers la case atteignable la plus loin du plus proche d'entre eux. Au contact,
 * il doit d'abord échapper au tacle.
 */
public final class FleeAction implements AiAction {

    @Override
    public boolean perform(AiTurn turn) {
        List<Fighter> enemies = turn.enemies();
        if (turn.movementPoints() <= 0 || enemies.isEmpty()) {
            return false;
        }
        MovementMap map = turn.movementMap();
        int self = turn.self().cellId();
        int current = safety(turn, enemies, self);
        Optional<Integer> safest = map.cells().stream()
                .max(Comparator.comparingInt((Integer cell) -> safety(turn, enemies, cell))
                        .thenComparing(Comparator.comparingInt(map::cost).reversed()));
        if (safest.isEmpty() || safety(turn, enemies, safest.get()) <= current) {
            return false;
        }
        if (!turn.escapeContact()) {
            return true;
        }
        return turn.moveTo(map, safest.get());
    }

    private static int safety(AiTurn turn, List<Fighter> enemies, int cell) {
        return MovementMap.nearest(turn.grid(), cell, enemies).orElse(0);
    }
}
