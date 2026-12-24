package fr.emu129.domain.ai.action;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import fr.emu129.domain.ai.core.AiTurn;
import fr.emu129.domain.ai.core.MovementMap;
import fr.emu129.domain.ai.core.SpellRole;
import fr.emu129.domain.fight.Fighter;

/**
 * Recule avec les PM qui restent, sans sortir de la portée de ses attaques : il pourra encore frapper au prochain
 * tour. Sans attaque, il s'éloigne tant qu'il peut.
 */
public final class KeepDistanceAction implements AiAction {

    @Override
    public boolean perform(AiTurn turn) {
        List<Fighter> enemies = turn.enemies();
        if (turn.movementPoints() <= 0 || enemies.isEmpty()) {
            return false;
        }
        int reach = turn.spells(SpellRole.ATTACK).stream().mapToInt(turn::reach).max().orElse(Integer.MAX_VALUE);
        MovementMap map = turn.movementMap();
        int current = distance(turn, turn.self().cellId(), enemies);
        Optional<Integer> refuge = map.cells().stream()
                .filter(cell -> distance(turn, cell, enemies) > current && distance(turn, cell, enemies) <= reach)
                .max(Comparator.comparingInt((Integer cell) -> distance(turn, cell, enemies))
                        .thenComparing(Comparator.comparingInt(map::cost).reversed()));
        if (refuge.isEmpty()) {
            return false;
        }
        return !turn.escapeContact() || turn.moveTo(map, refuge.get());
    }

    private static int distance(AiTurn turn, int cell, List<Fighter> enemies) {
        return MovementMap.nearest(turn.grid(), cell, enemies).orElse(0);
    }
}
