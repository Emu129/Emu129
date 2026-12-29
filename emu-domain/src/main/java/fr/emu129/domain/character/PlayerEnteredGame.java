package fr.emu129.domain.character;

import java.util.Objects;

import fr.emu129.domain.shared.DomainEvent;

/** Un personnage vient d'entrer en jeu : son client a sa fiche et ses objets, et peut recevoir des messages. */
public record PlayerEnteredGame(PlayerCharacter character) implements DomainEvent {

    public PlayerEnteredGame {
        Objects.requireNonNull(character, "character");
    }
}
