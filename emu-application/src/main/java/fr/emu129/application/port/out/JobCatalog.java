package fr.emu129.application.port.out;

import java.util.List;
import java.util.Optional;

import fr.emu129.domain.job.Job;
import fr.emu129.domain.job.JobExperienceTable;
import fr.emu129.domain.job.JobSkill;

/** Les métiers du jeu, leurs compétences, leurs outils et leur table d'expérience (base monde). */
public interface JobCatalog {

    List<Job> jobs();

    Optional<Job> job(int jobId);

    /** Compétences du métier, récoltes par niveau requis puis ateliers. */
    List<JobSkill> skillsOf(int jobId);

    JobExperienceTable experience();

    /** Vrai si cette arme est un outil du métier. */
    boolean isTool(int jobId, int itemTemplateId);
}
