package fr.emu129.application.port.in.game;

import fr.emu129.application.port.out.PlayerConnection;
import fr.emu129.domain.character.PlayerCharacter;

/** Fait apparaître le personnage sur sa carte ; les joueurs déjà présents en sont avertis. */
public interface EnterGameUseCase {

    /** @param gameMaster compte maître du jeu : canal administrateur et console */
    EnterGameResult enterGame(PlayerCharacter character, PlayerConnection connection, boolean gameMaster);

    default EnterGameResult enterGame(PlayerCharacter character, PlayerConnection connection) {
        return enterGame(character, connection, false);
    }
}
