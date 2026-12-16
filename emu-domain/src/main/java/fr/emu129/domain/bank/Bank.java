package fr.emu129.domain.bank;

import java.util.Objects;

import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;

/**
 * Coffre en banque d'un compte, partagé par tous ses personnages : des objets, rangés et empilés comme dans
 * un sac (jamais portés), et des kamas.
 *
 * @param items objets du coffre ; leurs opérations décrivent les changements à sauvegarder
 */
public record Bank(Inventory items, Kamas kamas) {

    public static final Bank EMPTY = new Bank(Inventory.EMPTY, Kamas.ZERO);

    public Bank {
        Objects.requireNonNull(items, "items");
        Objects.requireNonNull(kamas, "kamas");
        if (items.items().stream().anyMatch(Item::isEquipped)) {
            throw new IllegalArgumentException("Nothing is worn in a bank");
        }
    }

    /** Comme en 1.29 : chaque consultation coûte un kama par objet différent rangé dans le coffre. */
    public long openingCost() {
        return items.items().size();
    }
}
