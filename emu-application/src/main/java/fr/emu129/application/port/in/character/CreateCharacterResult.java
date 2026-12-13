package fr.emu129.application.port.in.character;

import fr.emu129.domain.character.PlayerCharacter;

public sealed interface CreateCharacterResult {

    record Created(PlayerCharacter character) implements CreateCharacterResult {
    }

    record InvalidName() implements CreateCharacterResult {
    }

    record NameAlreadyTaken() implements CreateCharacterResult {
    }

    record AccountFull() implements CreateCharacterResult {
    }

    record InvalidAppearance() implements CreateCharacterResult {
    }

    record Vetoed(String reason) implements CreateCharacterResult {
    }
}
