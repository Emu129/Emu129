package fr.emu129.application.port.in.character;

import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;

import fr.emu129.domain.character.Characteristics;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.job.JobProgress;

/**
 * Le personnage choisi, avec ses objets, ses caractéristiques équipement compris, ses sorts, son livre des
 * métiers et le métier qu'il exerce (celui de l'outil qu'il porte).
 *
 * @param restedEnergy énergie regagnée depuis sa déconnexion
 * @param restedLife   points de vie regagnés depuis sa déconnexion
 */
public record SelectedCharacter(PlayerCharacter character, Inventory inventory, Characteristics characteristics,
                                Spellbook spellbook, List<JobProgress> jobs, OptionalInt currentJob,
                                int restedEnergy, int restedLife) {

    /** Sans outil de métier en main. */
    public SelectedCharacter(PlayerCharacter character, Inventory inventory, Characteristics characteristics,
                             Spellbook spellbook, List<JobProgress> jobs) {
        this(character, inventory, characteristics, spellbook, jobs, OptionalInt.empty(), 0, 0);
    }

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
        Objects.requireNonNull(currentJob, "currentJob");
    }
}
