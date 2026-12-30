package fr.emu129.domain.bot;

import java.util.Objects;

import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.job.CharacterJob;
import fr.emu129.domain.job.CharacterJobs;

/** Un bot tel qu'il est gardé d'une connexion à l'autre : le personnage, ce qu'il porte et ce qu'il sait faire. */
public record BotProfile(PlayerCharacter character, Inventory inventory, Spellbook spellbook, CharacterJobs jobs) {

    public BotProfile {
        Objects.requireNonNull(character, "character");
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(spellbook, "spellbook");
        Objects.requireNonNull(jobs, "jobs");
    }

    /** Sans métier. */
    public BotProfile(PlayerCharacter character, Inventory inventory, Spellbook spellbook) {
        this(character, inventory, spellbook, CharacterJobs.NONE);
    }

    public BotProfile with(PlayerCharacter changed) {
        return new BotProfile(changed, inventory, spellbook, jobs);
    }

    public BotProfile carrying(Inventory changed) {
        return new BotProfile(character, changed, spellbook, jobs);
    }

    public BotProfile knowing(Spellbook changed) {
        return new BotProfile(character, inventory, changed, jobs);
    }

    public BotProfile practising(CharacterJob job) {
        return new BotProfile(character, inventory, spellbook, jobs.with(job));
    }
}
