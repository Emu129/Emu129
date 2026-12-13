package fr.emu129.domain.character;

import fr.emu129.domain.shared.DomainEvent;

public record CharacterSelected(PlayerCharacter character) implements DomainEvent {
}
