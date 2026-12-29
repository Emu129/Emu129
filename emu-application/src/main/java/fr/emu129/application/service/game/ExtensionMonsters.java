package fr.emu129.application.service.game;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import fr.emu129.application.port.out.CombatDataRepository;
import fr.emu129.application.port.out.MonsterRepository;
import fr.emu129.domain.item.WeaponStats;
import fr.emu129.domain.monster.Aggression;
import fr.emu129.domain.monster.ArchmonsterZone;
import fr.emu129.domain.monster.FixedMonsterGroup;
import fr.emu129.domain.monster.MapMonsterRules;
import fr.emu129.domain.monster.MonsterGradeStats;
import fr.emu129.domain.monster.MonsterLoot;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.spell.Spell;

/** Les monstres des modules de gameplay : ceux que leurs sorts invoquent. Aucune carte ne les fait apparaître. */
public final class ExtensionMonsters {

    private final Map<Integer, MonsterTemplate> added = new ConcurrentHashMap<>();
    private final Map<Integer, List<MonsterGradeStats>> grades = new ConcurrentHashMap<>();

    /** @throws IllegalArgumentException si un autre module a déjà pris ce numéro */
    public void add(MonsterTemplate monster, List<MonsterGradeStats> itsGrades) {
        if (added.putIfAbsent(monster.id(), monster) != null) {
            throw new IllegalArgumentException("Monster " + monster.id() + " is already added");
        }
        grades.put(monster.id(), List.copyOf(itsGrades));
    }

    /** Les monstres de cette base, avec ceux des modules. */
    public MonsterRepository over(MonsterRepository world) {
        return new ExtendedMonsters(Objects.requireNonNull(world, "world"), added);
    }

    /** Les données de combat de cette base, avec les grades des monstres des modules. */
    public CombatDataRepository over(CombatDataRepository world) {
        return new ExtendedCombatData(Objects.requireNonNull(world, "world"), grades);
    }

    private record ExtendedMonsters(MonsterRepository world, Map<Integer, MonsterTemplate> added)
            implements MonsterRepository {

        @Override
        public int countMonsters() {
            return world.countMonsters();
        }

        @Override
        public Map<Integer, MonsterTemplate> findMonsters(Collection<Integer> ids) {
            Map<Integer, MonsterTemplate> found = new HashMap<>(world.findMonsters(ids));
            ids.stream().filter(added::containsKey).forEach(id -> found.put(id, added.get(id)));
            return Map.copyOf(found);
        }

        @Override
        public Set<Integer> findUncapturable(Collection<Integer> ids) {
            return world.findUncapturable(ids);
        }

        @Override
        public Map<Integer, Aggression> findAggressions(int mapId) {
            return world.findAggressions(mapId);
        }

        @Override
        public Optional<MapMonsterRules> findRules(int mapId) {
            return world.findRules(mapId);
        }

        @Override
        public List<FixedMonsterGroup> findFixedGroups(int mapId) {
            return world.findFixedGroups(mapId);
        }

        @Override
        public ArchmonsterZone findArchmonsters(int mapId) {
            return world.findArchmonsters(mapId);
        }

        @Override
        public void replaceRules(MapMonsterRules rules) {
            world.replaceRules(rules);
        }
    }

    private record ExtendedCombatData(CombatDataRepository world, Map<Integer, List<MonsterGradeStats>> grades)
            implements CombatDataRepository {

        @Override
        public Optional<Spell> findSpell(int spellId) {
            return world.findSpell(spellId);
        }

        @Override
        public List<MonsterGradeStats> findMonsterGrades(int monsterId) {
            List<MonsterGradeStats> added = grades.get(monsterId);
            return added == null ? world.findMonsterGrades(monsterId) : added;
        }

        @Override
        public MonsterLoot findMonsterLoot(int monsterId) {
            return world.findMonsterLoot(monsterId);
        }

        @Override
        public Optional<WeaponStats> findWeapon(int templateId) {
            return world.findWeapon(templateId);
        }
    }
}
