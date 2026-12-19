package fr.emu129.domain.ai.action;

import java.util.Comparator;
import java.util.List;

import fr.emu129.domain.ai.core.AiTurn;
import fr.emu129.domain.ai.core.MovementMap;
import fr.emu129.domain.ai.core.SpellRole;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.spell.SpellLevel;

/**
 * Donne un bonus à un allié (lui compris) qui ne l'a pas déjà, le plus proche des ennemis d'abord : c'est lui qui
 * en profitera le plus vite.
 */
public final class BoostAllyAction implements AiAction {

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
            for (Fighter ally : allies) {
                boolean alreadyBoosted = turn.fight().buffs(ally.id()).stream()
                        .anyMatch(buff -> buff.spellId() == spell.spellId());
                if (!alreadyBoosted && turn.cast(spell, ally.cellId())) {
                    return true;
                }
            }
        }
        return false;
    }
}
