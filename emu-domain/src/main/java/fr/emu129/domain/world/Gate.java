package fr.emu129.domain.world;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

import fr.emu129.domain.character.MapPosition;

/**
 * Une ou plusieurs portes qui s'ouvrent ensemble quelque temps : par un levier, ou d'elles-mêmes dès que leurs dalles
 * sont occupées.
 *
 * @param doors      cellules des dessins qui s'animent
 * @param passages   cellules qu'on ne traverse que porte ouverte
 * @param levers     leviers qui l'ouvrent ; aucun : elle s'ouvre dès que ses conditions sont remplies
 * @param conditions ce qu'il faut réunir pour qu'elle s'ouvre
 * @param opening    temps qu'elle reste ouverte
 * @param maze       labyrinthe où une seule porte reste ouverte à la fois
 */
public record Gate(int id, Set<MapPosition> doors, Set<MapPosition> passages, Set<MapPosition> levers,
                   List<Condition> conditions, Duration opening, Optional<String> maze) {

    public Gate {
        doors = Set.copyOf(doors);
        passages = Set.copyOf(passages);
        levers = Set.copyOf(levers);
        conditions = List.copyOf(conditions);
        Objects.requireNonNull(maze, "maze");
        if (opening.isNegative() || opening.isZero()) {
            throw new IllegalArgumentException("A gate stays open for a while: " + opening);
        }
        if (levers.isEmpty() && conditions.isEmpty()) {
            throw new IllegalArgumentException("Nothing opens gate " + id);
        }
    }

    /** Vrai si elle s'ouvre sans levier dès que quelqu'un se tient où il faut sur cette carte. */
    public boolean opensBySteppingOn(int mapId) {
        return levers.isEmpty() && conditions.stream().flatMap(condition -> condition.cells().stream())
                .anyMatch(cell -> cell.mapId() == mapId);
    }

    public boolean excludes(Gate other) {
        return maze.isPresent() && maze.equals(other.maze()) && id != other.id();
    }

    /**
     * Ce qui doit occuper l'une de ces cellules.
     *
     * @param itemTemplateId l'objet à y poser, pour une dalle qui en attend un
     */
    public record Condition(Occupant occupant, Set<MapPosition> cells, OptionalInt itemTemplateId) {

        public Condition {
            Objects.requireNonNull(occupant, "occupant");
            cells = Set.copyOf(cells);
            if (cells.isEmpty() || itemTemplateId.isPresent() != (occupant == Occupant.ITEM)) {
                throw new IllegalArgumentException("Invalid gate condition: " + occupant + " on " + cells);
            }
        }
    }

    public enum Occupant {
        /** Un joueur debout sur la dalle. */
        PLAYER,
        /** Un objet précis posé dessus. */
        ITEM,
        /** Un groupe de monstres. */
        MONSTERS
    }
}
