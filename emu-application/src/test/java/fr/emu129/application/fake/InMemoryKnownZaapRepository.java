package fr.emu129.application.fake;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import fr.emu129.application.port.out.KnownZaapRepository;
import fr.emu129.domain.character.CharacterId;

public final class InMemoryKnownZaapRepository implements KnownZaapRepository {

    private final Map<CharacterId, Set<Integer>> known = new HashMap<>();

    @Override
    public Set<Integer> findKnown(CharacterId id) {
        return Set.copyOf(known.getOrDefault(id, Set.of()));
    }

    @Override
    public void add(CharacterId id, int mapId) {
        known.computeIfAbsent(id, key -> new HashSet<>()).add(mapId);
    }
}
