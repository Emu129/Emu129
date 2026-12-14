package fr.emu129.application.service.character;

import java.util.List;
import java.util.Objects;

import fr.emu129.application.port.in.character.CharacterOverview;
import fr.emu129.application.port.in.character.CountCharactersUseCase;
import fr.emu129.application.port.in.character.ListCharactersUseCase;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.InventoryRepository;
import fr.emu129.domain.account.AccountId;

/** Lecture seule des personnages d'un compte. */
public final class ListCharactersService implements ListCharactersUseCase, CountCharactersUseCase {

    private final CharacterRepository characters;
    private final InventoryRepository inventories;

    public ListCharactersService(CharacterRepository characters, InventoryRepository inventories) {
        this.characters = Objects.requireNonNull(characters, "characters");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
    }

    @Override
    public List<CharacterOverview> listCharacters(AccountId accountId) {
        return characters.findByAccount(accountId).stream()
                .map(character -> new CharacterOverview(character,
                        inventories.load(character.id()).accessories()))
                .toList();
    }

    @Override
    public int countCharacters(AccountId accountId) {
        return characters.countByAccount(accountId);
    }
}
