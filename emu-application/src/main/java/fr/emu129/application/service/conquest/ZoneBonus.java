package fr.emu129.application.service.conquest;

import fr.emu129.domain.character.CharacterId;

/** Ce que la zone où se trouve un joueur ajoute à ce qu'il gagne : expérience, butin et récoltes. */
@FunctionalInterface
public interface ZoneBonus {

    ZoneBonus NONE = characterId -> 0;

    /** En pour cent ; négatif dans une zone de l'ennemi. */
    int percentFor(CharacterId characterId);
}
