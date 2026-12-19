package fr.emu129.application.service.character;

import java.time.Clock;
import java.util.List;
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
import fr.emu129.domain.item.InventoryChange;
import fr.emu129.domain.item.LivingItems;

public final class SelectCharacterService implements SelectCharacterUseCase {

    private final CharacterRepository characters;
    private final InventoryRepository inventories;
    private final DomainEventPublisher events;
    private final Spellbooks spellbooks;
    private final Clock clock;

    public SelectCharacterService(CharacterRepository characters, InventoryRepository inventories,
                                  DomainEventPublisher events, Spellbooks spellbooks) {
        this(characters, inventories, events, spellbooks, Clock.systemUTC());
    }

    /** @param clock heure qui décide de l'humeur des objets vivants (maigres après trois jours sans repas) */
    public SelectCharacterService(CharacterRepository characters, InventoryRepository inventories,
                                  DomainEventPublisher events, Spellbooks spellbooks, Clock clock) {
        this.characters = Objects.requireNonNull(characters, "characters");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.events = Objects.requireNonNull(events, "events");
        this.spellbooks = Objects.requireNonNull(spellbooks, "spellbooks");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public Optional<SelectedCharacter> selectCharacter(AccountId accountId, CharacterId characterId) {
        return characters.findById(characterId)
                .filter(character -> character.belongsTo(accountId))
                .map(character -> {
                    events.publish(new CharacterSelected(character));
                    Inventory inventory = withCurrentMoods(character.id(), inventories.load(character.id()));
                    return new SelectedCharacter(character, inventory,
                            Characteristics.of(character, inventory.equipmentStats()), spellbooks.of(character));
                });
    }

    /** Les objets vivants arrivent avec leur humeur du moment, sauvegardée. */
    private Inventory withCurrentMoods(CharacterId owner, Inventory inventory) {
        List<InventoryChange.EffectsChanged> changes = LivingItems.refreshMoods(inventory, clock.instant());
        if (changes.isEmpty()) {
            return inventory;
        }
        changes.forEach(changed -> inventories.updateEffects(changed.itemId(), changed.effects()));
        return inventories.load(owner);
    }
}
