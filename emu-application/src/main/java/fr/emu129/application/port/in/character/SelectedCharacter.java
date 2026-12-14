package fr.emu129.application.port.in.character;

import java.util.Objects;

import fr.emu129.domain.character.Characteristics;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.item.Inventory;

/** Le personnage choisi, avec ses objets et ses caractéristiques équipement compris. */
public record SelectedCharacter(PlayerCharacter character, Inventory inventory, Characteristics characteristics) {

    public SelectedCharacter {
        Objects.requireNonNull(character, "character");
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(characteristics, "characteristics");
    }
}
