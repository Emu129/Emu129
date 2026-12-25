package fr.emu129.application.port.in.item;

import java.util.List;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.ItemShortcut;

/** La barre d'objets d'un personnage : n'importe quel objet du sac ou porté y a sa place. */
public interface ManageItemShortcutsUseCase {

    /** Ses raccourcis, par case croissante. */
    List<ItemShortcut> shortcuts(CharacterId characterId);

    /**
     * Met un objet du personnage dans une case, à la place du raccourci qui s'y trouvait.
     *
     * @return false si l'objet n'est pas à lui ou si la case n'existe pas
     */
    boolean add(CharacterId characterId, int position, long itemId);

    /**
     * Déplace un raccourci ; celui qui occupait la case prend l'ancienne.
     *
     * @return false si la case de départ est vide ou si celle d'arrivée n'existe pas
     */
    boolean move(CharacterId characterId, int from, int to);

    /** @return false si la case était déjà vide */
    boolean remove(CharacterId characterId, int position);
}
