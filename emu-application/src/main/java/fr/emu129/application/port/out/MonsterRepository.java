package fr.emu129.application.port.out;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import fr.emu129.domain.monster.FixedMonsterGroup;
import fr.emu129.domain.monster.MapMonsterRules;
import fr.emu129.domain.monster.MonsterTemplate;

/** Monstres de la base monde : les espèces, et ce que chaque carte fait apparaître. */
public interface MonsterRepository {

    int countMonsters();

    Map<Integer, MonsterTemplate> findMonsters(Collection<Integer> ids);

    Optional<MapMonsterRules> findRules(int mapId);

    List<FixedMonsterGroup> findFixedGroups(int mapId);

    void saveMonsters(Collection<MonsterTemplate> monsters);

    void saveRules(Collection<MapMonsterRules> rules);

    void saveFixedGroups(Collection<FixedMonsterGroup> groups);
}
