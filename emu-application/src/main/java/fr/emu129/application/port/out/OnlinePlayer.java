package fr.emu129.application.port.out;

import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.world.MapActor;
import fr.emu129.domain.world.MovementPath;
import fr.emu129.domain.world.Orientation;

/**
 * Un personnage en jeu, avec le lien vers son client.
 *
 * @param movement   déplacement annoncé mais pas encore terminé (le client anime, puis confirme par GKK)
 * @param gameMaster compte maître du jeu : canal administrateur et console
 */
public record OnlinePlayer(PlayerCharacter character, Orientation orientation, PlayerConnection connection,
                           Optional<MovementPath> movement, boolean gameMaster) {

    public OnlinePlayer {
        Objects.requireNonNull(character, "character");
        Objects.requireNonNull(orientation, "orientation");
        Objects.requireNonNull(connection, "connection");
        Objects.requireNonNull(movement, "movement");
    }

    public OnlinePlayer(PlayerCharacter character, Orientation orientation, PlayerConnection connection) {
        this(character, orientation, connection, Optional.empty(), false);
    }

    public OnlinePlayer(PlayerCharacter character, Orientation orientation, PlayerConnection connection,
                        boolean gameMaster) {
        this(character, orientation, connection, Optional.empty(), gameMaster);
    }

    public int mapId() {
        return character.position().mapId();
    }

    public int cellId() {
        return character.position().cellId();
    }

    public MapActor toActor() {
        return new MapActor(character, orientation);
    }

    public OnlinePlayer moving(MovementPath path) {
        return new OnlinePlayer(character, orientation, connection, Optional.of(path), gameMaster);
    }

    /** Position finale, déplacement terminé. */
    public OnlinePlayer standingAt(MapPosition position, Orientation newOrientation) {
        return new OnlinePlayer(character.movedTo(position), newOrientation, connection, Optional.empty(), gameMaster);
    }
}
