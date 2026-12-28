package fr.emu129.application.service.item;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.InventoryChange;

/** Compte les combats des friandises : leurs bonus disparaissent après le dernier, ceux d'un PNJ dès le premier. */
public final class Boosts {

    private final Inventories inventories;

    public Boosts(Inventories inventories) {
        this.inventories = Objects.requireNonNull(inventories, "inventories");
    }

    /** Le joueur a fini un combat, hors défi. */
    public void fightFought(CharacterId owner) {
        Inventory inventory = inventories.of(owner);
        List<InventoryChange> over = new ArrayList<>(inventory.spendBoostFight());
        over.addAll(inventory.dropBlessings());
        inventories.apply(owner, inventory, over);
    }
}
