package fr.emu129.domain.ai.action;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

import fr.emu129.domain.ai.core.AiTurn;
import fr.emu129.domain.ai.core.MovementMap;
import fr.emu129.domain.ai.core.SpellRole;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.spell.AreaOfEffect;
import fr.emu129.domain.spell.SpellLevel;

/** Invoque au plus près d'un ennemi, tant qu'il a droit à une invocation de plus. */
public final class SummonAction implements AiAction {

    @Override
    public boolean perform(AiTurn turn) {
        Fighter self = turn.self();
        if (!turn.fight().canSummon(self.id())) {
            return false;
        }
        Set<Integer> occupied = turn.fight().occupiedCells();
        for (SpellLevel spell : turn.spells(SpellRole.SUMMON)) {
            List<Integer> cells = turn.grid().area(new AreaOfEffect('C', turn.reach(spell)), self.cellId(),
                    self.cellId()).stream().sorted(Comparator.comparingInt(cell -> MovementMap.nearest(turn.grid(),
                    cell, turn.enemies()).orElse(0))).toList();
            for (int cell : cells) {
                if (!occupied.contains(cell) && turn.cast(spell, cell)) {
                    return true;
                }
            }
        }
        return false;
    }
}
