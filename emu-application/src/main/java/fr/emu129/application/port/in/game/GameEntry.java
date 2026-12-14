package fr.emu129.application.port.in.game;

import java.util.Objects;

import fr.emu129.domain.character.CharacterSheet;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.world.GameMap;

/** Tout ce que le client doit recevoir pour afficher le personnage en jeu. */
public record GameEntry(CharacterSheet sheet, GameMap map, Inventory inventory) {

    public GameEntry {
        Objects.requireNonNull(sheet, "sheet");
        Objects.requireNonNull(map, "map");
        Objects.requireNonNull(inventory, "inventory");
    }
}
