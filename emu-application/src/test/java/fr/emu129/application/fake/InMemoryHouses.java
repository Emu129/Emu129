package fr.emu129.application.fake;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import fr.emu129.application.port.out.HouseRepository;
import fr.emu129.domain.house.House;
import fr.emu129.domain.world.HouseDoor;

public final class InMemoryHouses implements HouseRepository {

    private final Map<Integer, House> houses = new HashMap<>();
    private final Map<Integer, Integer> rooms = new HashMap<>();
    private final List<HouseDoor> doors = new ArrayList<>();

    /** Pour préparer un test : une maison et les cartes de ses pièces. */
    public InMemoryHouses house(House house, int... roomMapIds) {
        houses.put(house.id(), house);
        for (int mapId : roomMapIds) {
            rooms.put(mapId, house.id());
        }
        return this;
    }

    public InMemoryHouses door(HouseDoor door) {
        doors.add(door);
        return this;
    }

    @Override
    public Optional<House> find(int houseId) {
        return Optional.ofNullable(houses.get(houseId));
    }

    @Override
    public Optional<House> findByRoom(int mapId) {
        return Optional.ofNullable(rooms.get(mapId)).flatMap(this::find);
    }

    @Override
    public List<Integer> findRooms(int houseId) {
        return rooms.entrySet().stream().filter(room -> room.getValue() == houseId).map(Map.Entry::getKey).sorted()
                .toList();
    }

    @Override
    public List<HouseDoor> findDoors(int houseId) {
        return doors.stream().filter(door -> door.houseId() == houseId).toList();
    }

    @Override
    public List<HouseDoor> findDoorsOn(int mapId) {
        return doors.stream().filter(door -> door.door().mapId() == mapId).toList();
    }
}
