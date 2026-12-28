package fr.emu129.domain.scene;

import java.util.Objects;

import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.shared.DomainEvent;
import fr.emu129.domain.world.GameMap;

/** Un personnage vient d'apparaître sur une carte (entrée en jeu, plus tard changement de carte). */
public record PlayerEnteredMap(PlayerCharacter character, GameMap map) implements DomainEvent {

    public PlayerEnteredMap {
        Objects.requireNonNull(character, "character");
        Objects.requireNonNull(map, "map");
    }
}
