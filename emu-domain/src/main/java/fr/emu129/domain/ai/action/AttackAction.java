package fr.emu129.domain.ai.action;

import java.util.List;

import fr.emu129.domain.ai.core.AiTurn;
import fr.emu129.domain.ai.core.SpellRole;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.spell.SpellLevel;

/** Frappe un ennemi depuis là où il est : ses sorts les plus chers d'abord, sur l'ennemi le plus proche. */
public final class AttackAction implements AiAction {

    @Override
    public boolean perform(AiTurn turn) {
        List<Fighter> enemies = turn.enemies();
        for (SpellLevel spell : turn.spells(SpellRole.ATTACK)) {
            for (Fighter enemy : enemies) {
                if (turn.cast(spell, enemy.cellId())) {
                    return true;
                }
            }
        }
        return false;
    }
}
