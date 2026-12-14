package fr.emu129.application.fake;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import fr.emu129.application.port.out.CombatDataRepository;
import fr.emu129.domain.monster.MonsterGradeStats;
import fr.emu129.domain.monster.MonsterLoot;
import fr.emu129.domain.spell.Spell;

public final class InMemoryCombatData implements CombatDataRepository {

    private final Map<Integer, Spell> spells = new HashMap<>();
    private final Map<Integer, List<MonsterGradeStats>> grades = new HashMap<>();
    private final Map<Integer, MonsterLoot> loot = new HashMap<>();

    public InMemoryCombatData save(Spell spell) {
        spells.put(spell.id(), spell);
        return this;
    }

    public InMemoryCombatData save(int monsterId, List<MonsterGradeStats> monsterGrades) {
        grades.put(monsterId, List.copyOf(monsterGrades));
        return this;
    }

    public InMemoryCombatData save(MonsterLoot monsterLoot) {
        loot.put(monsterLoot.monsterId(), monsterLoot);
        return this;
    }

    @Override
    public MonsterLoot findMonsterLoot(int monsterId) {
        return loot.getOrDefault(monsterId, MonsterLoot.none(monsterId));
    }

    @Override
    public Optional<Spell> findSpell(int spellId) {
        return Optional.ofNullable(spells.get(spellId));
    }

    @Override
    public List<MonsterGradeStats> findMonsterGrades(int monsterId) {
        return grades.getOrDefault(monsterId, List.of());
    }
}
