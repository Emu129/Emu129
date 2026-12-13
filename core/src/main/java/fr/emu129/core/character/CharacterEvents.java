package fr.emu129.core.character;

import fr.emu129.core.event.GameEvent;

/** Événements publiés APRÈS une action sur les personnages. */
public final class CharacterEvents {

    private CharacterEvents() {
    }

    public record Created(GameCharacter character) implements GameEvent {
    }

    public record Deleted(GameCharacter character) implements GameEvent {
    }

    public record Selected(GameCharacter character) implements GameEvent {
    }
}
