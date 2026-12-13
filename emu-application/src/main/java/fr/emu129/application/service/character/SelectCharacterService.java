package fr.emu129.application.service.character;

import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.character.SelectCharacterUseCase;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.DomainEventPublisher;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterSelected;
import fr.emu129.domain.character.PlayerCharacter;

public final class SelectCharacterService implements SelectCharacterUseCase {

    private final CharacterRepository characters;
    private final DomainEventPublisher events;

    public SelectCharacterService(CharacterRepository characters, DomainEventPublisher events) {
        this.characters = Objects.requireNonNull(characters, "characters");
        this.events = Objects.requireNonNull(events, "events");
    }

    @Override
    public Optional<PlayerCharacter> selectCharacter(AccountId accountId, CharacterId characterId) {
        Optional<PlayerCharacter> selected = characters.findById(characterId)
                .filter(character -> character.belongsTo(accountId));
        selected.ifPresent(character -> events.publish(new CharacterSelected(character)));
        return selected;
    }
}
