package fr.emu129.domain.world;

import java.util.List;

import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.npc.Npc;

/** Habitants d'une carte qui ne sont pas des joueurs. */
public record MapPopulation(List<Npc> npcs, List<MonsterGroup> monsterGroups) {

    public static final MapPopulation EMPTY = new MapPopulation(List.of(), List.of());

    public MapPopulation {
        npcs = List.copyOf(npcs);
        monsterGroups = List.copyOf(monsterGroups);
    }
}
