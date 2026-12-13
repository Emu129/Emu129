package fr.emu129.domain.world;

import java.util.Objects;

import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.shared.DomainEvent;

/** Un personnage a quitté sa carte (déconnexion, plus tard changement de carte). */
public record PlayerLeftMap(PlayerCharacter character, int mapId) implements DomainEvent {

    public PlayerLeftMap {
        Objects.requireNonNull(character, "character");
    }
}
