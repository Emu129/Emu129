package fr.emu129.application.port.in.character;

import fr.emu129.domain.account.AccountId;

public interface CountCharactersUseCase {

    int countCharacters(AccountId accountId);
}
