package fr.emu129.domain.bot;

import java.util.Objects;

import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.item.Inventory;

/** Un bot tel qu'il est gardé d'une connexion à l'autre : le personnage, ce qu'il porte et ce qu'il sait faire. */
public record BotProfile(PlayerCharacter character, Inventory inventory, Spellbook spellbook) {

    public BotProfile {
        Objects.requireNonNull(character, "character");
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(spellbook, "spellbook");
    }

    public BotProfile with(PlayerCharacter changed) {
        return new BotProfile(changed, inventory, spellbook);
    }

    public BotProfile carrying(Inventory changed) {
        return new BotProfile(character, changed, spellbook);
    }

    public BotProfile knowing(Spellbook changed) {
        return new BotProfile(character, inventory, changed);
    }
}
