package fr.emu129.application.port.in.character;

import java.util.List;

import fr.emu129.domain.account.AccountId;

public interface ListCharactersUseCase {

    List<CharacterOverview> listCharacters(AccountId accountId);
}
