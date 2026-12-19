package fr.emu129.domain.ai.action;

import fr.emu129.domain.ai.core.AiTurn;

/** Une action élémentaire du monstre : un sort lancé ou un déplacement, déjà appliqué au combat. */
@FunctionalInterface
public interface AiAction {

    /** @return vrai s'il a fait quelque chose ; faux si l'action ne sert à rien ou n'est pas possible */
    boolean perform(AiTurn turn);
}
