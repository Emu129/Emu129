package fr.emu129.application.port.out;

import java.util.List;
import java.util.Optional;

import fr.emu129.domain.house.House;
import fr.emu129.domain.world.HouseDoor;

/** Les maisons du monde, leurs pièces et leurs portes, dans la base monde. */
public interface HouseRepository {

    Optional<House> find(int houseId);

    /** La maison dont cette carte est une pièce. */
    Optional<House> findByRoom(int mapId);

    /** Les cartes de ses pièces. */
    List<Integer> findRooms(int houseId);

    /** Ses portes sur la rue, de la première à la dernière. */
    List<HouseDoor> findDoors(int houseId);

    /** Les portes de maison qui sont sur cette carte. */
    List<HouseDoor> findDoorsOn(int mapId);
}
