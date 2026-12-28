package fr.emu129.domain.ai.action;

import java.util.function.Predicate;

import fr.emu129.domain.ai.core.AiTurn;

/** Une action élémentaire du monstre : un sort lancé ou un déplacement, déjà appliqué au combat. */
@FunctionalInterface
public interface AiAction {

    /** @return vrai s'il a fait quelque chose ; faux si l'action ne sert à rien ou n'est pas possible */
    boolean perform(AiTurn turn);

    /** La même action, tentée seulement dans cette situation. */
    default AiAction when(Predicate<AiTurn> situation) {
        return turn -> situation.test(turn) && perform(turn);
    }

    /** La même action, sauf dans cette situation. */
    default AiAction unless(Predicate<AiTurn> situation) {
        return when(situation.negate());
    }
}
