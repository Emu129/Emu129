package fr.emu129.application.port.out;

import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.job.CharacterJobs;
import fr.emu129.domain.job.Forgemagic;
import fr.emu129.domain.job.JobProgress;

/** Les métiers : expérience, récolte, artisanat, forgemagie. */
public sealed interface JobNotification extends GameNotification {

    /** Tout le livre des métiers : compétences, niveaux et expérience, options. */
    record JobsShown(List<JobProgress> jobs) implements JobNotification {
        public JobsShown {
            jobs = List.copyOf(jobs);
        }
    }

    /** L'expérience des métiers a changé, sans nouveau niveau. */
    record JobExperienceChanged(List<JobProgress> jobs) implements JobNotification {
        public JobExperienceChanged {
            jobs = List.copyOf(jobs);
        }
    }

    /** « Tu as appris le métier %1. » */
    record JobLearned(int jobId) implements JobNotification {
    }

    /** Le métier ne peut pas être appris. */
    record JobLearningRefused(CharacterJobs.Refusal refusal, int jobId) implements JobNotification {
    }

    /** « Ton métier %1 passe niveau %2. » */
    record JobLevelReached(int jobId, int level) implements JobNotification {
    }

    /** Le métier est oublié et quitte le livre des métiers. */
    record JobForgotten(int jobId) implements JobNotification {
    }

    /**
     * Le métier que le joueur exerce change : celui de l'outil qu'il porte, s'il exerce ce métier. Le client
     * propose les compétences de ce métier sur les objets du décor.
     */
    record CurrentJobChanged(OptionalInt jobId) implements JobNotification {
        public CurrentJobChanged {
            Objects.requireNonNull(jobId, "jobId");
        }
    }

    /** Le nombre d'exemplaires qu'un personnage vient de récolter, affiché au-dessus de sa tête. */
    record HarvestedQuantityShown(CharacterId characterId, int quantity) implements JobNotification {
        public HarvestedQuantityShown {
            Objects.requireNonNull(characterId, "characterId");
        }
    }

    /** Issue d'une recette à l'atelier. */
    enum CraftResult {
        /** L'objet est fabriqué. */
        CRAFTED,
        /** La recette existe mais a échoué. */
        FAILED,
        /** Ces ingrédients ne donnent rien. */
        NO_RECIPE
    }

    /** Une recette vient d'être tentée à l'atelier ; templateId : l'objet fabriqué (0 si aucun). */
    record CraftEnded(CraftResult result, int templateId) implements JobNotification {
        public CraftEnded {
            Objects.requireNonNull(result, "result");
        }
    }

    /**
     * Une rune ou une potion vient d'être passée : réussite critique, neutre (des effets ont baissé) ou échec (avec
     * ou sans baisse).
     */
    record ForgemagicApplied(Forgemagic.Outcome outcome, boolean lostPower) implements JobNotification {
        public ForgemagicApplied {
            Objects.requireNonNull(outcome, "outcome");
        }
    }

    /** Combien de fois la recette posée sera faite. */
    record CraftQuantityChanged(int quantity) implements JobNotification {
    }

    /** La recette va être faite autant de fois à la suite. */
    record CraftLoopStarted(int total) implements JobNotification {
    }

    /** La recette vient d'être faite pour la done-ième fois sur total. */
    record CraftLoopProgressed(int done, int total) implements JobNotification {
    }

    /** Pourquoi la recette n'est plus refaite. */
    enum CraftLoopEnd {
        /** Tous les objets sont fabriqués. */
        DONE(1),
        /** Le joueur a arrêté. */
        INTERRUPTED(2),
        /** Plus assez d'ingrédients. */
        OUT_OF_INGREDIENTS(3),
        /** La recette ne donne rien. */
        NO_RECIPE(4);

        private final int code;

        CraftLoopEnd(int code) {
            this.code = code;
        }

        public int code() {
            return code;
        }
    }

    record CraftLoopEnded(CraftLoopEnd end) implements JobNotification {
        public CraftLoopEnded {
            Objects.requireNonNull(end, "end");
        }
    }

    /** Travail à deux dans un atelier : voir {@link JointCraftEvent}. */
    record JointCraftChanged(JointCraftEvent event) implements JobNotification {
        public JointCraftChanged {
            Objects.requireNonNull(event, "event");
        }
    }
}
