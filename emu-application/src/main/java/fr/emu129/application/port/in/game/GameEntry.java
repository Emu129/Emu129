package fr.emu129.application.port.in.game;

import java.util.Objects;

import fr.emu129.domain.character.Characteristics;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.world.GameMap;

/**
 * Tout ce que le client doit recevoir pour afficher le personnage en jeu.
 *
 * @param experienceFloor   expérience du niveau actuel
 * @param experienceCeiling expérience du niveau suivant, -1 au niveau maximal
 */
public record GameEntry(PlayerCharacter character, GameMap map, Characteristics characteristics,
                        long experienceFloor, long experienceCeiling) {

    public GameEntry {
        Objects.requireNonNull(character, "character");
        Objects.requireNonNull(map, "map");
        Objects.requireNonNull(characteristics, "characteristics");
    }
}
