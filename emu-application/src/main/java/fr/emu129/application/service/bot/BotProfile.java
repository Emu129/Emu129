package fr.emu129.application.service.bot;

import java.util.Objects;

import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.item.Inventory;

/** Tout ce que la base garderait d'un vrai personnage. */
record BotProfile(PlayerCharacter character, Inventory inventory, Spellbook spellbook) {

    BotProfile {
        Objects.requireNonNull(character, "character");
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(spellbook, "spellbook");
    }

    BotProfile with(PlayerCharacter changed) {
        return new BotProfile(changed, inventory, spellbook);
    }

    BotProfile carrying(Inventory changed) {
        return new BotProfile(character, changed, spellbook);
    }

    BotProfile knowing(Spellbook changed) {
        return new BotProfile(character, inventory, changed);
    }
}
