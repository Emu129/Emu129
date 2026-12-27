package fr.emu129.domain.mount;

import java.util.Objects;

import fr.emu129.domain.item.Inventory;

/**
 * Ce que porte la dragodinde équipée d'un personnage. Elle se vide avant de quitter son cavalier.
 *
 * @param maxPods ce qu'elle peut porter à son niveau
 */
public record MountBag(Inventory items, int maxPods) {

    public MountBag {
        Objects.requireNonNull(items, "items");
    }

    public int usedPods() {
        return items.usedPods();
    }

    /** Combien d'exemplaires de ce poids elle peut encore porter. */
    public int roomFor(int weight) {
        int free = Math.max(0, maxPods - usedPods());
        return weight <= 0 ? Integer.MAX_VALUE : free / weight;
    }
}
