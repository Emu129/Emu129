package fr.emu129.application.service.character;

import java.util.List;
import java.util.Objects;

import fr.emu129.application.port.in.character.CharacterOverview;
import fr.emu129.application.port.in.character.SummarizeCharactersUseCase;
import fr.emu129.application.port.in.character.ListCharactersUseCase;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.CharacterSummary;
import fr.emu129.application.port.out.InventoryRepository;
import fr.emu129.application.port.out.MerchantRepository;
import fr.emu129.domain.account.AccountId;

/** Lecture seule des personnages d'un compte. */
public final class ListCharactersService implements ListCharactersUseCase, SummarizeCharactersUseCase {

    private final CharacterRepository characters;
    private final InventoryRepository inventories;
    private final MerchantRepository merchants;

    public ListCharactersService(CharacterRepository characters, InventoryRepository inventories,
                                 MerchantRepository merchants) {
        this.characters = Objects.requireNonNull(characters, "characters");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.merchants = Objects.requireNonNull(merchants, "merchants");
    }

    @Override
    public List<CharacterOverview> listCharacters(AccountId accountId) {
        return characters.findByAccount(accountId).stream()
                .map(character -> new CharacterOverview(character,
                        inventories.load(character.id()).accessories(),
                        merchants.standOf(character.id()).isPresent()))
                .toList();
    }

    @Override
    public List<CharacterSummary> summarizeCharacters(AccountId accountId) {
        return characters.findByAccount(accountId).stream()
                .map(character -> new CharacterSummary(character.name().value(), character.breed().id(),
                        character.level().value()))
                .toList();
    }
}
