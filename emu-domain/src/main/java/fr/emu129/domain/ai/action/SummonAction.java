package fr.emu129.domain.ai.action;

import java.util.Set;

import fr.emu129.domain.ai.core.AiTurn;
import fr.emu129.domain.ai.core.SpellRole;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.spell.AreaOfEffect;
import fr.emu129.domain.spell.SpellLevel;

/** Invoque sur une case libre à côté de lui, tant qu'il a droit à une invocation de plus. */
public final class SummonAction implements AiAction {

    @Override
    public boolean perform(AiTurn turn) {
        Fighter self = turn.self();
        if (!turn.fight().canSummon(self.id())) {
            return false;
        }
        Set<Integer> occupied = turn.fight().occupiedCells();
        for (SpellLevel spell : turn.spells(SpellRole.SUMMON)) {
            for (int cell : turn.grid().area(new AreaOfEffect('C', 1), self.cellId(), self.cellId())) {
                if (!occupied.contains(cell) && turn.cast(spell, cell)) {
                    return true;
                }
            }
        }
        return false;
    }
}
