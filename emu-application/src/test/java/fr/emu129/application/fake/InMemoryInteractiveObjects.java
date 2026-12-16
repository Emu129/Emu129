package fr.emu129.application.fake;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import fr.emu129.application.port.out.InteractiveObjectRepository;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.world.HouseDoor;
import fr.emu129.domain.world.Skill;

public final class InMemoryInteractiveObjects implements InteractiveObjectRepository {

    private final Map<Integer, Integer> graphics = new HashMap<>();
    private final Map<Integer, Skill> skills = new HashMap<>();
    private final List<HouseDoor> doors = new ArrayList<>();

    /** Pour préparer un test : le dessin gfxId est un objet de ce type. */
    public InMemoryInteractiveObjects graphic(int gfxId, int typeId) {
        graphics.put(gfxId, typeId);
        return this;
    }

    public InMemoryInteractiveObjects skill(Skill skill) {
        skills.put(skill.id(), skill);
        return this;
    }

    public InMemoryInteractiveObjects door(HouseDoor door) {
        doors.add(door);
        return this;
    }

    @Override
    public Optional<Integer> findTypeOfGraphic(int gfxId) {
        return Optional.ofNullable(graphics.get(gfxId));
    }

    @Override
    public Optional<Skill> findSkill(int skillId) {
        return Optional.ofNullable(skills.get(skillId));
    }

    @Override
    public Optional<HouseDoor> findHouseDoor(MapPosition door) {
        return doors.stream().filter(candidate -> candidate.door().equals(door)).findFirst();
    }

    @Override
    public List<HouseDoor> findHouseDoorsOn(int mapId) {
        return doors.stream().filter(door -> door.door().mapId() == mapId).toList();
    }
}
