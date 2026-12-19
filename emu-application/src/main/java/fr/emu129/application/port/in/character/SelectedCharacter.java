package fr.emu129.application.port.in.character;

import java.util.List;
import java.util.Objects;

import fr.emu129.domain.character.Characteristics;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.job.JobProgress;

/**
 * Le personnage choisi, avec ses objets, ses caractéristiques équipement compris, ses sorts et son livre des
 * métiers.
 */
public record SelectedCharacter(PlayerCharacter character, Inventory inventory, Characteristics characteristics,
                                Spellbook spellbook, List<JobProgress> jobs) {

    /** Sans métier. */
    public SelectedCharacter(PlayerCharacter character, Inventory inventory, Characteristics characteristics,
                             Spellbook spellbook) {
        this(character, inventory, characteristics, spellbook, List.of());
    }

    public SelectedCharacter {
        Objects.requireNonNull(character, "character");
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(characteristics, "characteristics");
        Objects.requireNonNull(spellbook, "spellbook");
        jobs = List.copyOf(jobs);
    }
}
