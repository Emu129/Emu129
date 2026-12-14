package fr.emu129.application.port.in.character;

import java.util.Optional;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.CharacterId;

public interface SelectCharacterUseCase {

    Optional<SelectedCharacter> selectCharacter(AccountId accountId, CharacterId characterId);
}
