package fr.emu129.application.service.character;

import java.util.List;
import java.util.Objects;

import fr.emu129.application.port.in.character.CountCharactersUseCase;
import fr.emu129.application.port.in.character.ListCharactersUseCase;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.PlayerCharacter;

/** Lecture seule des personnages d'un compte. */
public final class ListCharactersService implements ListCharactersUseCase, CountCharactersUseCase {

    private final CharacterRepository characters;

    public ListCharactersService(CharacterRepository characters) {
        this.characters = Objects.requireNonNull(characters, "characters");
    }

    @Override
    public List<PlayerCharacter> listCharacters(AccountId accountId) {
        return characters.findByAccount(accountId);
    }

    @Override
    public int countCharacters(AccountId accountId) {
        return characters.countByAccount(accountId);
    }
}
