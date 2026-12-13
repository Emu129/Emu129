package fr.emu129.application.port.in.game;

import fr.emu129.domain.character.CharacterId;

/** Retire le personnage du jeu (déconnexion) ; les joueurs de sa carte le voient disparaître. */
public interface LeaveGameUseCase {

    void leaveGame(CharacterId characterId);
}
