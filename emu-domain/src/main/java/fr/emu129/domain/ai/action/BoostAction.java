package fr.emu129.domain.ai.action;

import java.util.Comparator;
import java.util.List;

import fr.emu129.domain.ai.core.AiTurn;
import fr.emu129.domain.ai.core.MovementMap;
import fr.emu129.domain.ai.core.SpellRole;
import fr.emu129.domain.fight.DamageForecast;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.spell.SpellLevel;

/**
 * Donne un bonus à un allié (lui compris) qui ne l'a pas déjà, le plus proche des ennemis d'abord : c'est lui qui
 * en profitera le plus vite. Chaque sort part une fois par tour au plus, et seulement s'il reste de quoi frapper
 * ensuite.
 */
public final class BoostAction implements AiAction {

    @Override
    public boolean perform(AiTurn turn) {
        List<Fighter> enemies = turn.enemies();
        if (enemies.isEmpty()) {
            return false;
        }
        List<Fighter> allies = turn.allies().stream()
                .sorted(Comparator.comparingInt((Fighter ally) -> MovementMap.nearest(turn.grid(), ally.cellId(),
                        enemies).orElse(Integer.MAX_VALUE)).thenComparingLong(Fighter::id))
                .toList();
        for (SpellLevel spell : turn.spells(SpellRole.BOOST)) {
            if (turn.alreadyCast(spell) || !turn.sparesAttack(spell)) {
                continue;
            }
            for (Fighter ally : allies) {
                if (turn.canCast(spell, ally.cellId()) && helps(turn, spell, ally.cellId())
                        && turn.cast(spell, ally.cellId())) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Il renforce plus d'alliés que d'ennemis, sans compter ceux qui ont déjà ce bonus. */
    private static boolean helps(AiTurn turn, SpellLevel spell, int cell) {
        List<Fighter> reached = DamageForecast.reached(turn.fight(), turn.grid(), turn.self(), spell, cell);
        long allies = reached.stream().filter(target -> target.team() == turn.self().team())
                .filter(target -> !turn.carries(target, spell)).count();
        return allies > reached.stream().filter(target -> target.team() != turn.self().team()).count();
    }
}
