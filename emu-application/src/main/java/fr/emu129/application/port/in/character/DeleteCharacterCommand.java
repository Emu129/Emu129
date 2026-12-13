package fr.emu129.application.port.in.character;

import java.util.Objects;

import fr.emu129.domain.account.Account;
import fr.emu129.domain.character.CharacterId;

public record DeleteCharacterCommand(Account account, CharacterId characterId, String secretAnswer) {

    public DeleteCharacterCommand {
        Objects.requireNonNull(account, "account");
        Objects.requireNonNull(characterId, "characterId");
    }
}
