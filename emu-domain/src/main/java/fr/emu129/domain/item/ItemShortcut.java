package fr.emu129.domain.item;

import java.util.List;

/**
 * Un raccourci de la barre d'objets, comme dans Dofus Retro : il désigne un objet par son modèle et ses effets.
 * L'objet reste dans le sac, et le raccourci reste dans la barre quand le personnage n'en a plus.
 *
 * @param position case de la barre, de 1 à BAR_SIZE
 */
public record ItemShortcut(int position, int templateId, List<ItemEffect> effects) {

    /** Autant de cases que la barre de sorts : 14 visibles, les suivantes dans la barre déplaçable du client. */
    public static final int BAR_SIZE = 28;

    public ItemShortcut {
        effects = List.copyOf(effects);
        if (!isPosition(position)) {
            throw new IllegalArgumentException("Invalid shortcut position: " + position);
        }
    }

    public static ItemShortcut to(Item item, int position) {
        return new ItemShortcut(position, item.template().id(), item.effects());
    }

    public static boolean isPosition(int position) {
        return position >= 1 && position <= BAR_SIZE;
    }

    public ItemShortcut at(int newPosition) {
        return new ItemShortcut(newPosition, templateId, effects);
    }
}
