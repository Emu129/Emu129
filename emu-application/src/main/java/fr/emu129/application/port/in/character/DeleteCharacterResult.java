package fr.emu129.application.port.in.character;

public sealed interface DeleteCharacterResult {

    record Deleted() implements DeleteCharacterResult {
    }

    record NotFound() implements DeleteCharacterResult {
    }

    record WrongSecretAnswer() implements DeleteCharacterResult {
    }
}
