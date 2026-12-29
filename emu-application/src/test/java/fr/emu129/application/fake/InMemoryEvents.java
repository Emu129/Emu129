package fr.emu129.application.fake;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import fr.emu129.application.port.out.EventRepository;
import fr.emu129.domain.calendar.EggHunt;
import fr.emu129.domain.calendar.GiftMission;
import fr.emu129.domain.calendar.LuckyMask;
import fr.emu129.domain.calendar.MonsterReplacement;
import fr.emu129.domain.calendar.WorldEvent;
import fr.emu129.domain.npc.NpcSpawn;

/** Le contenu des événements, en mémoire. */
public final class InMemoryEvents implements EventRepository {

    private final Map<WorldEvent, List<MonsterReplacement>> replacements = new HashMap<>();
    private final Map<Integer, Integer> curses = new HashMap<>();
    private final List<LuckyMask> masks = new ArrayList<>();
    private final Map<WorldEvent, List<NpcSpawn>> npcs = new HashMap<>();
    private final List<GiftMission> missions = new ArrayList<>();
    private final Map<WorldEvent, Map<Integer, List<Integer>>> wanderers = new HashMap<>();
    private final Map<WorldEvent, EggHunt> hunts = new HashMap<>();

    public InMemoryEvents hide(WorldEvent event, EggHunt hunt) {
        hunts.put(event, hunt);
        return this;
    }

    @Override
    public Optional<EggHunt> findEggHunt(WorldEvent event) {
        return Optional.ofNullable(hunts.get(event));
    }

    public InMemoryEvents welcome(WorldEvent event, NpcSpawn spawn) {
        npcs.computeIfAbsent(event, key -> new ArrayList<>()).add(spawn);
        return this;
    }

    public InMemoryEvents assign(GiftMission mission) {
        missions.add(mission);
        return this;
    }

    @Override
    public List<NpcSpawn> findNpcs(WorldEvent event) {
        return npcs.getOrDefault(event, List.of());
    }

    @Override
    public List<GiftMission> findGiftMissions() {
        return missions;
    }

    public InMemoryEvents replace(WorldEvent event, MonsterReplacement... added) {
        replacements.computeIfAbsent(event, key -> new ArrayList<>()).addAll(List.of(added));
        return this;
    }

    public InMemoryEvents curse(int monsterId, int itemTemplateId) {
        curses.put(monsterId, itemTemplateId);
        return this;
    }

    public InMemoryEvents mask(LuckyMask mask) {
        masks.add(mask);
        return this;
    }

    public InMemoryEvents wander(WorldEvent event, int monsterId, List<Integer> maps) {
        wanderers.computeIfAbsent(event, key -> new HashMap<>()).put(monsterId, maps);
        return this;
    }

    @Override
    public List<MonsterReplacement> findReplacements(WorldEvent event) {
        return replacements.getOrDefault(event, List.of());
    }

    @Override
    public Map<Integer, Integer> findCurses() {
        return curses;
    }

    @Override
    public List<LuckyMask> findMasks() {
        return masks;
    }

    @Override
    public Map<Integer, List<Integer>> findWanderers(WorldEvent event) {
        return wanderers.getOrDefault(event, Map.of());
    }
}
