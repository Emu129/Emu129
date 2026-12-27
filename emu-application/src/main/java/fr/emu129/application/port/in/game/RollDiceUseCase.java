package fr.emu129.application.port.in.game;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.chat.ChatChannel;

/** Lance des dés devant les joueurs d'un canal (« /roll »). */
public interface RollDiceUseCase {

    RollDiceResult rollDice(CharacterId roller, ChatChannel channel, int count, int faces);
}
