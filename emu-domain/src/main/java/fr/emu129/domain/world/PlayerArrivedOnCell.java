package fr.emu129.domain.world;

import java.util.Objects;

import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.shared.DomainEvent;

/** Un personnage vient de terminer un déplacement ; {@code character} porte déjà sa nouvelle position. */
public record PlayerArrivedOnCell(PlayerCharacter character) implements DomainEvent {

    public PlayerArrivedOnCell {
        Objects.requireNonNull(character, "character");
    }
}
