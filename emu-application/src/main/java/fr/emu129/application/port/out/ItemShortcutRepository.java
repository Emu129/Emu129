package fr.emu129.application.port.out;

import java.util.List;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.ItemShortcut;

/** La barre d'objets de chaque personnage. */
public interface ItemShortcutRepository {

    /** Ses raccourcis, par case croissante. */
    List<ItemShortcut> load(CharacterId owner);

    /** Enregistre le raccourci dans sa case, à la place de celui qui s'y trouvait. */
    void save(CharacterId owner, ItemShortcut shortcut);

    void delete(CharacterId owner, int position);
}
