package fr.emu129.application.port.in.character;

import java.util.List;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.PlayerCharacter;

public interface ListCharactersUseCase {

    List<PlayerCharacter> listCharacters(AccountId accountId);
}
