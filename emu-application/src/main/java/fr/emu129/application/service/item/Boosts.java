package fr.emu129.application.service.item;

import java.util.Objects;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.Inventory;

/** Compte les combats des friandises : leurs bonus disparaissent après le dernier. */
public final class Boosts {

    private final Inventories inventories;

    public Boosts(Inventories inventories) {
        this.inventories = Objects.requireNonNull(inventories, "inventories");
    }

    /** Le joueur a fini un combat, hors défi. */
    public void fightFought(CharacterId owner) {
        Inventory inventory = inventories.of(owner);
        inventories.apply(owner, inventory, inventory.spendBoostFight());
    }
}
