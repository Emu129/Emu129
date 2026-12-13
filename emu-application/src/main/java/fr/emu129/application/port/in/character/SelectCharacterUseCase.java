package fr.emu129.application.port.in.character;

import java.util.Optional;

import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;

public interface SelectCharacterUseCase {

    Optional<PlayerCharacter> selectCharacter(AccountId accountId, CharacterId characterId);
}
