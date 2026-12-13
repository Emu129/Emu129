package fr.emu129.application.port.out;

import java.util.Objects;

import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.world.MapActor;
import fr.emu129.domain.world.Orientation;

/** Un personnage en jeu, avec le lien vers son client. */
public record OnlinePlayer(PlayerCharacter character, Orientation orientation, PlayerConnection connection) {

    public OnlinePlayer {
        Objects.requireNonNull(character, "character");
        Objects.requireNonNull(orientation, "orientation");
        Objects.requireNonNull(connection, "connection");
    }

    public int mapId() {
        return character.position().mapId();
    }

    public MapActor toActor() {
        return new MapActor(character, orientation);
    }
}
