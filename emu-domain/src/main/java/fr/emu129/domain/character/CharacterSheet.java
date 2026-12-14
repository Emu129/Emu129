package fr.emu129.domain.character;

import java.util.Objects;

/**
 * Fiche d'un personnage telle que le joueur la consulte.
 *
 * @param experienceFloor   expérience du niveau actuel
 * @param experienceCeiling expérience du niveau suivant, -1 au niveau maximal
 */
public record CharacterSheet(PlayerCharacter character, Characteristics characteristics, long experienceFloor,
                             long experienceCeiling) {

    public CharacterSheet {
        Objects.requireNonNull(character, "character");
        Objects.requireNonNull(characteristics, "characteristics");
    }
}
