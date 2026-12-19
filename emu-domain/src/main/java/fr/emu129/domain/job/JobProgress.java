package fr.emu129.domain.job;

import java.util.List;
import java.util.Objects;

/**
 * Un métier tel que le livre des métiers du client l'affiche : niveau, expérience et compétences connues.
 *
 * @param floor   expérience minimale du niveau
 * @param ceiling expérience à atteindre pour le niveau suivant
 * @param skills  compétences connues à ce niveau
 */
public record JobProgress(CharacterJob job, long floor, long ceiling, List<JobSkill> skills) {

    public JobProgress {
        Objects.requireNonNull(job, "job");
        skills = List.copyOf(skills);
    }

    /** Cases de la fenêtre de fabrication, et chance de réussir en les remplissant toutes. */
    public int craftSlots() {
        return Crafting.slots(job.level());
    }

    public int fullCraftChance() {
        return Crafting.fullSlotsChance(job.level());
    }
}
