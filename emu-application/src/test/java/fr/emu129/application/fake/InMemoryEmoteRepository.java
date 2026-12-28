package fr.emu129.application.fake;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import fr.emu129.application.port.out.EmoteRepository;
import fr.emu129.domain.character.CharacterId;

public final class InMemoryEmoteRepository implements EmoteRepository {

    private final Map<CharacterId, Set<Integer>> learned = new HashMap<>();

    @Override
    public Set<Integer> learned(CharacterId characterId) {
        return Set.copyOf(learned.getOrDefault(characterId, Set.of()));
    }

    @Override
    public boolean learn(CharacterId characterId, int emoteId) {
        return learned.computeIfAbsent(characterId, id -> new HashSet<>()).add(emoteId);
    }
}
