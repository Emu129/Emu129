package fr.emu129.domain.ai.action;

import fr.emu129.domain.ai.core.AiTurn;
import fr.emu129.domain.ai.core.SpellRole;
import fr.emu129.domain.spell.SpellLevel;

/**
 * Explose sur sa propre case dès qu'il a assez de PA, quoi qu'il en coûte aux siens ; sinon se charge, une fois par
 * tour, d'un bonus qui s'ajoute à ceux qu'il a déjà.
 */
public final class CountdownAction implements AiAction {

    @Override
    public boolean perform(AiTurn turn) {
        return castOnSelf(turn, SpellRole.ATTACK) || castOnSelf(turn, SpellRole.BOOST);
    }

    private static boolean castOnSelf(AiTurn turn, SpellRole role) {
        for (SpellLevel spell : turn.spells(role)) {
            if (!turn.alreadyCast(spell) && turn.cast(spell, turn.self().cellId())) {
                return true;
            }
        }
        return false;
    }
}
