package fr.emu129.core.character;

/** Issue d'une demande de création de personnage. */
public sealed interface CreationResult {

    record Created(GameCharacter character) implements CreationResult {
    }

    record NameTaken() implements CreationResult {
    }

    record InvalidName() implements CreationResult {
    }

    record AccountFull() implements CreationResult {
    }

    /** Refus pour une autre raison : classe inconnue, ou plugin qui a annulé la création. */
    record Refused(String reason) implements CreationResult {
    }
}
