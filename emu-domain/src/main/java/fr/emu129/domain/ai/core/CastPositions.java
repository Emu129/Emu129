package fr.emu129.domain.ai.core;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import fr.emu129.domain.fight.FightGrid;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.spell.AreaOfEffect;
import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.domain.spell.SpellLevel;

/** D'où lancer ses sorts pour toucher quelqu'un. */
public final class CastPositions {

    private CastPositions() {
    }

    /** Les cases libres (ou la sienne) d'où l'un de ces sorts, qu'il peut payer, atteint l'une de ces cibles. */
    public static Set<Integer> of(AiTurn turn, Collection<SpellLevel> spells, List<Fighter> targets) {
        FightGrid grid = turn.grid();
        int self = turn.self().cellId();
        Set<Integer> occupied = turn.fight().occupiedCells();
        Set<Integer> positions = new HashSet<>();
        for (SpellLevel spell : spells) {
            if (spell.actionPoints() > turn.actionPoints()) {
                continue;
            }
            for (Fighter target : targets) {
                for (int cell : around(turn, spell, target.cellId())) {
                    boolean free = cell == self || !occupied.contains(cell);
                    int aimed = turn.reach(spell) == 0 ? cell : target.cellId();
                    if (free && !positions.contains(cell) && turn.canCastFrom(cell, spell, aimed)) {
                        positions.add(cell);
                    }
                }
            }
        }
        return positions;
    }

    /** Un sort lancé sur soi touche par sa zone ; les autres, par leur portée. */
    private static Set<Integer> around(AiTurn turn, SpellLevel spell, int target) {
        Set<Integer> cells = new HashSet<>();
        if (turn.reach(spell) > 0) {
            cells.addAll(turn.grid().area(new AreaOfEffect('C', turn.reach(spell)), target, target));
            return cells;
        }
        for (SpellEffect effect : spell.effects()) {
            if (!effect.targets().onlyCaster()) {
                cells.addAll(turn.grid().area(effect.area(), target, target));
            }
        }
        return cells;
    }
}
