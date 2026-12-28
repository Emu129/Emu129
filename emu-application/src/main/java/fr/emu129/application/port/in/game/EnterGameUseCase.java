package fr.emu129.application.port.in.game;

import java.util.Optional;

import fr.emu129.application.port.out.PlayerConnection;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;

/** Fait apparaître le personnage sur sa carte ; les joueurs déjà présents en sont avertis. */
public interface EnterGameUseCase {

    /** @param gameMaster compte maître du jeu : canal administrateur et console */
    EnterGameResult enterGame(PlayerCharacter character, PlayerConnection connection, boolean gameMaster);

    /**
     * De retour hors combat, le client recrée son contexte de jeu : la fiche et la carte où se trouve le
     * personnage. Vide s'il n'est pas en jeu, ou toujours en combat.
     */
    default Optional<GameEntry> resume(CharacterId characterId) {
        return Optional.empty();
    }

    /** @return vrai une seule fois par personnage : c'est le moment de lui montrer l'introduction du jeu */
    default boolean introduce(CharacterId characterId) {
        return false;
    }

    default EnterGameResult enterGame(PlayerCharacter character, PlayerConnection connection) {
        return enterGame(character, connection, false);
    }
}
