package fr.emu129.application.fake;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import fr.emu129.application.port.out.NpcRepository;
import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.npc.NpcTemplate;

public final class InMemoryNpcRepository implements NpcRepository {

    private final Map<Integer, NpcTemplate> templates = new HashMap<>();
    private final List<NpcSpawn> spawns = new ArrayList<>();

    @Override
    public int countSpawns() {
        return spawns.size();
    }

    @Override
    public List<NpcSpawn> findSpawnsOn(int mapId) {
        return spawns.stream().filter(spawn -> spawn.position().mapId() == mapId).toList();
    }

    @Override
    public Map<Integer, NpcTemplate> findTemplates(Collection<Integer> ids) {
        Map<Integer, NpcTemplate> found = new HashMap<>();
        ids.forEach(id -> {
            if (templates.containsKey(id)) {
                found.put(id, templates.get(id));
            }
        });
        return found;
    }

    @Override
    public void saveTemplates(Collection<NpcTemplate> newTemplates) {
        newTemplates.forEach(template -> templates.put(template.id(), template));
    }

    @Override
    public void saveSpawns(Collection<NpcSpawn> newSpawns) {
        spawns.addAll(newSpawns);
    }
}
