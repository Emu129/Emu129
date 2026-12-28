package fr.emu129.application.port.out;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import fr.emu129.domain.monster.Aggression;
import fr.emu129.domain.monster.ArchmonsterZone;
import fr.emu129.domain.monster.FixedMonsterGroup;
import fr.emu129.domain.monster.MapMonsterRules;
import fr.emu129.domain.monster.MonsterTemplate;

/** Monstres de la base monde : les espèces, et ce que chaque carte fait apparaître. */
public interface MonsterRepository {

    int countMonsters();

    Map<Integer, MonsterTemplate> findMonsters(Collection<Integer> ids);

    /** Parmi ces espèces, celles dont l'âme ne se capture pas. */
    Set<Integer> findUncapturable(Collection<Integer> ids);

    /** Les espèces agressives sur cette carte. */
    Map<Integer, Aggression> findAggressions(int mapId);

    Optional<MapMonsterRules> findRules(int mapId);

    List<FixedMonsterGroup> findFixedGroups(int mapId);

    /** Archimonstres des espèces que cette carte fait apparaître ; aucun dans un donjon. */
    ArchmonsterZone findArchmonsters(int mapId);

    /**
     * Remplace ce que la carte fait apparaître (nombre et taille des groupes, monstres possibles). Chaque niveau
     * du pool doit être l'un des grades du monstre.
     */
    void replaceRules(MapMonsterRules rules);
}
