package fr.emu129.application.port.out;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.npc.NpcTemplate;

/** Personnages non joueurs de la base monde : leurs apparences et leurs places. */
public interface NpcRepository {

    int countSpawns();

    List<NpcSpawn> findSpawnsOn(int mapId);

    Map<Integer, NpcTemplate> findTemplates(Collection<Integer> ids);

    void saveTemplates(Collection<NpcTemplate> templates);

    void saveSpawns(Collection<NpcSpawn> spawns);
}
