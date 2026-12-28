package fr.emu129.application.fake;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import fr.emu129.application.port.out.InteractiveObjectRepository;
import fr.emu129.domain.world.Skill;

public final class InMemoryInteractiveObjects implements InteractiveObjectRepository {

    private final Map<Integer, Integer> graphics = new HashMap<>();
    private final Map<Integer, Skill> skills = new HashMap<>();

    /** Pour préparer un test : le dessin gfxId est un objet de ce type. */
    public InMemoryInteractiveObjects graphic(int gfxId, int typeId) {
        graphics.put(gfxId, typeId);
        return this;
    }

    public InMemoryInteractiveObjects skill(Skill skill) {
        skills.put(skill.id(), skill);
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
    public List<Skill> findSkillsOn(int objectTypeId) {
        return skills.values().stream().filter(skill -> skill.objectTypeId() == objectTypeId)
                .sorted(Comparator.comparingInt(Skill::id)).toList();
    }
}
