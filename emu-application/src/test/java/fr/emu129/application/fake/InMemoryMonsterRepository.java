package fr.emu129.application.fake;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import fr.emu129.application.port.out.MonsterRepository;
import fr.emu129.domain.monster.Aggression;
import fr.emu129.domain.monster.ArchmonsterZone;
import fr.emu129.domain.monster.FixedMonsterGroup;
import fr.emu129.domain.monster.MapMonsterRules;
import fr.emu129.domain.monster.MonsterTemplate;

public final class InMemoryMonsterRepository implements MonsterRepository {

    private final Map<Integer, MonsterTemplate> monsters = new HashMap<>();
    private final Map<Integer, MapMonsterRules> rules = new HashMap<>();
    private final Map<Integer, Aggression> aggressions = new HashMap<>();
    private final Set<Integer> uncapturable = new HashSet<>();
    private final Map<Integer, ArchmonsterZone> archmonsters = new HashMap<>();
    private final List<FixedMonsterGroup> fixedGroups = new ArrayList<>();

    @Override
    public int countMonsters() {
        return monsters.size();
    }

    @Override
    public Map<Integer, MonsterTemplate> findMonsters(Collection<Integer> ids) {
        Map<Integer, MonsterTemplate> found = new HashMap<>();
        ids.forEach(id -> {
            if (monsters.containsKey(id)) {
                found.put(id, monsters.get(id));
            }
        });
        return found;
    }

    @Override
    public Set<Integer> findUncapturable(Collection<Integer> ids) {
        return ids.stream().filter(uncapturable::contains).collect(Collectors.toUnmodifiableSet());
    }

    /** Sur toutes les cartes. */
    @Override
    public Map<Integer, Aggression> findAggressions(int mapId) {
        return Map.copyOf(aggressions);
    }

    public void saveAggression(int monsterId, Aggression aggression) {
        aggressions.put(monsterId, aggression);
    }

    public void saveUncapturable(int monsterId) {
        uncapturable.add(monsterId);
    }

    @Override
    public Optional<MapMonsterRules> findRules(int mapId) {
        return Optional.ofNullable(rules.get(mapId));
    }

    @Override
    public List<FixedMonsterGroup> findFixedGroups(int mapId) {
        return fixedGroups.stream().filter(group -> group.position().mapId() == mapId).toList();
    }

    @Override
    public ArchmonsterZone findArchmonsters(int mapId) {
        return archmonsters.getOrDefault(mapId, ArchmonsterZone.NONE);
    }

    public void saveArchmonsters(int mapId, ArchmonsterZone zone) {
        archmonsters.put(mapId, zone);
    }

    public void saveMonsters(Collection<MonsterTemplate> newMonsters) {
        newMonsters.forEach(monster -> monsters.put(monster.id(), monster));
    }

    public void saveRules(Collection<MapMonsterRules> newRules) {
        newRules.forEach(rule -> rules.put(rule.mapId(), rule));
    }

    public void saveFixedGroups(Collection<FixedMonsterGroup> groups) {
        fixedGroups.addAll(groups);
    }

    @Override
    public void replaceRules(MapMonsterRules newRules) {
        rules.put(newRules.mapId(), newRules);
    }
}
