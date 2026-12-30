package fr.emu129.application.service.game;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Stream;

import fr.emu129.application.port.out.CombatDataRepository;
import fr.emu129.application.port.out.MonsterRepository;
import fr.emu129.domain.fight.ArrangedFight;
import fr.emu129.domain.item.WeaponStats;
import fr.emu129.domain.fight.MonsterScript;
import fr.emu129.domain.monster.Aggression;
import fr.emu129.domain.monster.ArchmonsterZone;
import fr.emu129.domain.monster.FixedMonsterGroup;
import fr.emu129.domain.monster.MapMonsterRules;
import fr.emu129.domain.monster.MonsterGradeStats;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.monster.MonsterLoot;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.monster.SummonedMonster;
import fr.emu129.domain.spell.Spell;
import fr.emu129.domain.world.MapPosition;

/**
 * Les monstres des modules de gameplay : ceux que leurs sorts invoquent. Aucune carte ne les fait apparaître. Un module peut
 * aussi ajouter du butin à tous les monstres.
 */
public final class ExtensionMonsters {

    private final Map<Integer, MonsterTemplate> added = new ConcurrentHashMap<>();
    private final Map<Integer, List<MonsterGradeStats>> grades = new ConcurrentHashMap<>();
    private final Map<Integer, Champions> champions = new ConcurrentHashMap<>();
    private final Map<Integer, MonsterScript> scripts = new ConcurrentHashMap<>();
    private final List<MonsterLoot.Drop> drops = new CopyOnWriteArrayList<>();
    private final Map<Integer, List<MonsterLoot.Drop>> ownDrops = new ConcurrentHashMap<>();
    private final Set<Integer> removedDrops = ConcurrentHashMap.newKeySet();

    /** @throws IllegalArgumentException si un autre module a déjà pris ce numéro */
    public void add(MonsterTemplate monster, List<MonsterGradeStats> itsGrades) {
        if (added.putIfAbsent(monster.id(), monster) != null) {
            throw new IllegalArgumentException("Monster " + monster.id() + " is already added");
        }
        grades.put(monster.id(), List.copyOf(itsGrades));
    }

    /** Ce monstre d'un module joue ses tours ainsi. */
    public void script(int monsterId, MonsterScript script) {
        if (scripts.putIfAbsent(monsterId, Objects.requireNonNull(script, "script")) != null) {
            throw new IllegalArgumentException("Monster " + monsterId + " already has a script");
        }
    }

    public Optional<MonsterScript> scriptOf(int monsterId) {
        return Optional.ofNullable(scripts.get(monsterId));
    }

    /** Ce monstre peut laisser cet objet, en plus de son butin. */
    public void addDrop(int monsterId, MonsterLoot.Drop drop) {
        ownDrops.computeIfAbsent(monsterId, id -> new CopyOnWriteArrayList<>()).add(Objects.requireNonNull(drop, "drop"));
    }

    /** Tous les monstres peuvent laisser cet objet, en plus de leur butin. */
    public void addDropToAll(MonsterLoot.Drop drop) {
        drops.add(Objects.requireNonNull(drop, "drop"));
    }

    /** Aucun monstre de la base ne laisse plus ces objets. */
    public void removeDrops(Collection<Integer> itemTemplateIds) {
        removedDrops.addAll(itemTemplateIds);
    }

    /** Pose sur la carte les monstres de ce combat : qui les attaque le lance, et ils restent là pour les suivants. */
    public void place(MapPosition position, ArrangedFight fight) {
        if (champions.putIfAbsent(position.mapId(), new Champions(position, fight)) != null) {
            throw new IllegalArgumentException("Map " + position.mapId() + " already has its champions");
        }
    }

    /** Le combat que lance ce groupe de cette carte, s'il est celui d'un module. */
    public Optional<ArrangedFight> fightOf(int mapId, MonsterGroup group) {
        return Optional.ofNullable(champions.get(mapId)).map(Champions::fight)
                .filter(fight -> fight.monsters().stream().map(SummonedMonster::monsterId).sorted().toList()
                        .equals(group.members().stream().map(member -> member.monster().id()).sorted().toList()));
    }

    private record Champions(MapPosition position, ArrangedFight fight) {

        FixedMonsterGroup group(Map<Integer, MonsterTemplate> known) {
            return new FixedMonsterGroup(position, fight.monsters().stream().map(champion -> {
                int level = known.get(champion.monsterId()).levels().get(champion.grade() - 1);
                return new FixedMonsterGroup.Member(champion.monsterId(), level, level);
            }).toList());
        }
    }

    /** Les monstres de cette base, avec ceux des modules. */
    public MonsterRepository over(MonsterRepository world) {
        return new ExtendedMonsters(Objects.requireNonNull(world, "world"), added, champions);
    }

    /** Les données de combat de cette base, avec les grades des monstres des modules et le butin qu'ils ajoutent. */
    public CombatDataRepository over(CombatDataRepository world) {
        return new ExtendedCombatData(Objects.requireNonNull(world, "world"), grades, drops, ownDrops, removedDrops);
    }

    private record ExtendedMonsters(MonsterRepository world, Map<Integer, MonsterTemplate> added,
                                    Map<Integer, Champions> champions) implements MonsterRepository {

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
            Champions standing = champions.get(mapId);
            return standing == null ? world.findFixedGroups(mapId)
                    : Stream.concat(world.findFixedGroups(mapId).stream(), Stream.of(standing.group(findMonsters(
                            standing.fight().monsters().stream().map(SummonedMonster::monsterId).distinct().toList()))))
                            .toList();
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

    private record ExtendedCombatData(CombatDataRepository world, Map<Integer, List<MonsterGradeStats>> grades,
                                      List<MonsterLoot.Drop> drops, Map<Integer, List<MonsterLoot.Drop>> ownDrops,
                                      Set<Integer> removedDrops)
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
            MonsterLoot loot = world.findMonsterLoot(monsterId);
            return new MonsterLoot(monsterId, loot.minKamas(), loot.maxKamas(),
                    Stream.of(loot.drops().stream().filter(drop -> !removedDrops.contains(drop.itemTemplateId())).toList(),
                                    ownDrops.getOrDefault(monsterId, List.of()), drops)
                            .flatMap(List::stream).toList());
        }

        @Override
        public Optional<WeaponStats> findWeapon(int templateId) {
            return world.findWeapon(templateId);
        }
    }
}
