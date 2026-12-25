package fr.emu129.application.service.item;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.item.ManageItemShortcutsUseCase;
import fr.emu129.application.port.out.ItemShortcutRepository;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.item.ItemShortcut;

public final class ItemShortcutsService implements ManageItemShortcutsUseCase {

    private final ItemShortcutRepository shortcuts;
    private final Inventories inventories;

    public ItemShortcutsService(ItemShortcutRepository shortcuts, Inventories inventories) {
        this.shortcuts = Objects.requireNonNull(shortcuts, "shortcuts");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
    }

    @Override
    public List<ItemShortcut> shortcuts(CharacterId characterId) {
        return shortcuts.load(characterId);
    }

    @Override
    public boolean add(CharacterId characterId, int position, long itemId) {
        if (!ItemShortcut.isPosition(position) || itemId < 1) {
            return false;
        }
        Optional<Item> item = inventories.of(characterId).find(new ItemId(itemId));
        item.ifPresent(owned -> shortcuts.save(characterId, ItemShortcut.to(owned, position)));
        return item.isPresent();
    }

    @Override
    public boolean move(CharacterId characterId, int from, int to) {
        Optional<ItemShortcut> moved = find(characterId, from);
        if (moved.isEmpty() || !ItemShortcut.isPosition(to) || from == to) {
            return false;
        }
        Optional<ItemShortcut> replaced = find(characterId, to);
        shortcuts.save(characterId, moved.get().at(to));
        replaced.ifPresentOrElse(other -> shortcuts.save(characterId, other.at(from)),
                () -> shortcuts.delete(characterId, from));
        return true;
    }

    @Override
    public boolean remove(CharacterId characterId, int position) {
        boolean used = find(characterId, position).isPresent();
        shortcuts.delete(characterId, position);
        return used;
    }

    private Optional<ItemShortcut> find(CharacterId characterId, int position) {
        return shortcuts.load(characterId).stream().filter(shortcut -> shortcut.position() == position).findFirst();
    }
}
