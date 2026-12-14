package fr.emu129.domain.monster;

import java.util.List;

/**
 * Ce qui peut apparaître sur une carte. Un même grade peut figurer plusieurs fois : il sort alors plus souvent.
 *
 * @param groupCount   nombre de groupes présents en même temps
 * @param maxGroupSize taille maximale d'un groupe
 */
public record MapMonsterRules(int mapId, List<MonsterGrade> pool, int groupCount, int maxGroupSize) {

    public MapMonsterRules {
        pool = List.copyOf(pool);
        if (groupCount < 0 || maxGroupSize < 0) {
            throw new IllegalArgumentException("Group count and size cannot be negative");
        }
    }

    public MapMonsterRules withSettings(int newGroupCount, int newMaxGroupSize) {
        return new MapMonsterRules(mapId, pool, newGroupCount, newMaxGroupSize);
    }

    public MapMonsterRules withPool(List<MonsterGrade> newPool) {
        return new MapMonsterRules(mapId, newPool, groupCount, maxGroupSize);
    }

    public boolean spawnsNothing() {
        return pool.isEmpty() || groupCount == 0 || maxGroupSize == 0;
    }
}
