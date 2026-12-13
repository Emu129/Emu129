package fr.emu129.domain.world;

import java.util.Objects;

import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.shared.DomainEvent;

/** Un personnage vient d'apparaître sur une carte (entrée en jeu, plus tard changement de carte). */
public record PlayerEnteredMap(PlayerCharacter character, GameMap map) implements DomainEvent {

    public PlayerEnteredMap {
        Objects.requireNonNull(character, "character");
        Objects.requireNonNull(map, "map");
    }
}
