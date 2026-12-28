package fr.emu129.application.port.out;

import java.util.List;

import fr.emu129.domain.world.MazeDoor;

/** Portes de la base monde qui s'ouvrent et se ferment au passage des joueurs. */
public interface MazeRepository {

    List<MazeDoor> findDoors();
}
