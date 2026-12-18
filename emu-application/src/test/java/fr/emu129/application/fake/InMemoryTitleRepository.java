package fr.emu129.application.fake;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import fr.emu129.application.port.out.TitleRepository;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Title;

public final class InMemoryTitleRepository implements TitleRepository {

    private final Map<CharacterId, Map<Integer, Title>> owned = new HashMap<>();
    private final Map<CharacterId, Integer> worn = new HashMap<>();

    @Override
    public List<Title> owned(CharacterId characterId) {
        return owned.getOrDefault(characterId, Map.of()).values().stream()
                .sorted(Comparator.comparingInt(Title::id)).toList();
    }

    @Override
    public Optional<Title> worn(CharacterId characterId) {
        return Optional.ofNullable(worn.get(characterId))
                .map(id -> owned.getOrDefault(characterId, Map.of()).get(id));
    }

    @Override
    public void grantAndWear(CharacterId characterId, Title title) {
        owned.computeIfAbsent(characterId, key -> new TreeMap<>()).put(title.id(), title);
        worn.put(characterId, title.id());
    }

    @Override
    public void wear(CharacterId characterId, Optional<Integer> titleId) {
        worn.remove(characterId);
        titleId.filter(id -> owned.getOrDefault(characterId, Map.of()).containsKey(id))
                .ifPresent(id -> worn.put(characterId, id));
    }

    @Override
    public boolean revoke(CharacterId characterId, int titleId) {
        if (worn.get(characterId) != null && worn.get(characterId) == titleId) {
            worn.remove(characterId);
        }
        return owned.getOrDefault(characterId, new HashMap<>()).remove(titleId) != null;
    }
}
