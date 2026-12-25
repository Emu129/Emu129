package fr.emu129.application.port.in.character;

import java.util.Objects;

import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.item.Accessories;

/**
 * Un personnage dans la liste du compte, avec ce qu'il porte de visible.
 *
 * @param merchant laissé en mode marchand
 */
public record CharacterOverview(PlayerCharacter character, Accessories accessories, boolean merchant) {

    public CharacterOverview {
        Objects.requireNonNull(character, "character");
        Objects.requireNonNull(accessories, "accessories");
    }
}
