package fr.emu129.domain.world;

import java.util.List;
import java.util.Objects;
import java.util.random.RandomGenerator;

import fr.emu129.domain.character.MapPosition;

/**
 * Salle de donjon : les vainqueurs de ses monstres passent à la salle suivante.
 *
 * @param nextRooms où mène la victoire ; s'il y en a plusieurs (labyrinthe), l'une d'elles au hasard
 */
public record DungeonRoom(int mapId, List<MapPosition> nextRooms) {

    public DungeonRoom {
        nextRooms = List.copyOf(nextRooms);
        if (nextRooms.isEmpty()) {
            throw new IllegalArgumentException("A dungeon room leads somewhere: " + mapId);
        }
    }

    /** La salle où arrivent les vainqueurs. */
    public MapPosition nextRoom(RandomGenerator random) {
        Objects.requireNonNull(random, "random");
        return nextRooms.size() == 1 ? nextRooms.getFirst() : nextRooms.get(random.nextInt(nextRooms.size()));
    }
}
