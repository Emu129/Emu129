package fr.emu129.network.game;

import java.util.Objects;

import fr.emu129.application.port.in.account.RedeemGameTicketUseCase;
import fr.emu129.application.port.in.character.CreateCharacterUseCase;
import fr.emu129.application.port.in.character.DeleteCharacterUseCase;
import fr.emu129.application.port.in.character.ListCharactersUseCase;
import fr.emu129.application.port.in.character.SelectCharacterUseCase;
import fr.emu129.application.port.in.character.SuggestCharacterNameUseCase;

/** Cas d'usage dont le serveur de jeu a besoin. */
public record GameUseCases(RedeemGameTicketUseCase redeemGameTicket,
                           ListCharactersUseCase listCharacters,
                           CreateCharacterUseCase createCharacter,
                           DeleteCharacterUseCase deleteCharacter,
                           SelectCharacterUseCase selectCharacter,
                           SuggestCharacterNameUseCase suggestCharacterName) {

    public GameUseCases {
        Objects.requireNonNull(redeemGameTicket, "redeemGameTicket");
        Objects.requireNonNull(listCharacters, "listCharacters");
        Objects.requireNonNull(createCharacter, "createCharacter");
        Objects.requireNonNull(deleteCharacter, "deleteCharacter");
        Objects.requireNonNull(selectCharacter, "selectCharacter");
        Objects.requireNonNull(suggestCharacterName, "suggestCharacterName");
    }
}
