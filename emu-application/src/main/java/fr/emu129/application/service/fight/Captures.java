package fr.emu129.application.service.fight;

import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.Fighter;

/** Où finit un joueur vaincu quand ses ennemis le retiennent. */
@FunctionalInterface
public interface Captures {

    /**
     * @param sentTo où sa défaite l'a envoyé
     * @return où il se trouve finalement ; {@code sentTo} si personne ne le retient
     */
    MapPosition hold(Fight fight, Fighter loser, MapPosition sentTo);
}
