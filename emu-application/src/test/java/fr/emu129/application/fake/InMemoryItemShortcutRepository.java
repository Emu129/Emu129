package fr.emu129.application.fake;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import fr.emu129.application.port.out.ItemShortcutRepository;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.ItemShortcut;

public final class InMemoryItemShortcutRepository implements ItemShortcutRepository {

    private final Map<CharacterId, Map<Integer, ItemShortcut>> shortcuts = new HashMap<>();

    @Override
    public List<ItemShortcut> load(CharacterId owner) {
        return List.copyOf(shortcuts.getOrDefault(owner, Map.of()).values());
    }

    @Override
    public void save(CharacterId owner, ItemShortcut shortcut) {
        shortcuts.computeIfAbsent(owner, key -> new TreeMap<>()).put(shortcut.position(), shortcut);
    }

    @Override
    public void delete(CharacterId owner, int position) {
        shortcuts.getOrDefault(owner, new HashMap<>()).remove(position);
    }
}
