package fr.emu129.application.service.character;

import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.character.SelectCharacterUseCase;
import fr.emu129.application.port.in.character.SelectedCharacter;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.DomainEventPublisher;
import fr.emu129.application.port.out.InventoryRepository;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterSelected;
import fr.emu129.domain.character.Characteristics;
import fr.emu129.domain.item.Inventory;

public final class SelectCharacterService implements SelectCharacterUseCase {

    private final CharacterRepository characters;
    private final InventoryRepository inventories;
    private final DomainEventPublisher events;
    private final Spellbooks spellbooks;

    public SelectCharacterService(CharacterRepository characters, InventoryRepository inventories,
                                  DomainEventPublisher events, Spellbooks spellbooks) {
        this.characters = Objects.requireNonNull(characters, "characters");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.events = Objects.requireNonNull(events, "events");
        this.spellbooks = Objects.requireNonNull(spellbooks, "spellbooks");
    }

    @Override
    public Optional<SelectedCharacter> selectCharacter(AccountId accountId, CharacterId characterId) {
        return characters.findById(characterId)
                .filter(character -> character.belongsTo(accountId))
                .map(character -> {
                    events.publish(new CharacterSelected(character));
                    Inventory inventory = inventories.load(character.id());
                    return new SelectedCharacter(character, inventory,
                            Characteristics.of(character, inventory.equipmentStats()), spellbooks.of(character));
                });
    }
}
