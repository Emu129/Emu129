package fr.emu129.domain.character;

import fr.emu129.domain.shared.DomainEvent;

public record CharacterCreated(PlayerCharacter character) implements DomainEvent {
}
