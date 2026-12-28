package fr.emu129.protocol.outgoing;

import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;

/** Les métiers : livre, ateliers et artisanat. */
public sealed interface JobResponse extends ServerMessage {

    /** ECK3|cases;compétence : la fenêtre de fabrication d'un atelier s'ouvre. */
    record WorkshopOpened(int slots, int skillId) implements JobResponse {
        @Override
        public String encode() {
            return "ECK3|" + slots + ';' + skillId;
        }
    }

    /**
     * Issue d'une recette : EcK;modèle (objet fabriqué), EcEF (recette ratée) ou EcEI (la recette ne donne rien).
     */
    record CraftResult(Outcome outcome, int templateId) implements JobResponse {

        public enum Outcome {
            CRAFTED,
            FAILED,
            NO_RECIPE
        }

        public CraftResult {
            Objects.requireNonNull(outcome, "outcome");
        }

        @Override
        public String encode() {
            return switch (outcome) {
                case CRAFTED -> "EcK;" + templateId;
                case FAILED -> "EcEF";
                case NO_RECIPE -> "EcEI";
            };
        }
    }

    /** EQ&lt;nombre&gt; : combien de fois la recette posée sera faite. */
    record CraftQuantity(int quantity) implements JobResponse {
        @Override
        public String encode() {
            return "EQ" + quantity;
        }
    }

    /** Ed&lt;nombre&gt; : la recette va être faite autant de fois à la suite. */
    record CraftLoopStart(int total) implements JobResponse {
        @Override
        public String encode() {
            return "Ed" + total;
        }
    }

    /** EA&lt;faites&gt;;&lt;total&gt; : une recette de la série est faite. */
    record CraftLoopProgress(int done, int total) implements JobResponse {
        @Override
        public String encode() {
            return "EA" + done + ';' + total;
        }
    }

    /** Ea&lt;raison&gt; : fin des recettes refaites (1 toutes faites, 2 arrêt, 3 plus d'ingrédients, 4 rien). */
    record CraftLoopEnd(int reason) implements JobResponse {
        @Override
        public String encode() {
            return "Ea" + reason;
        }
    }

    /** OT&lt;métier&gt; : le métier que le joueur exerce, celui de l'outil qu'il porte ; OT seul : aucun. */
    record CurrentJob(OptionalInt jobId) implements JobResponse {
        public CurrentJob {
            Objects.requireNonNull(jobId, "jobId");
        }

        @Override
        public String encode() {
            return jobId.isPresent() ? "OT" + jobId.getAsInt() : "OT";
        }
    }

    /**
     * JS|métier;compétence~a~b~0~c,…|… : les compétences de chaque métier, pour le livre des métiers et les
     * objets interactifs. Récolte : a et b les exemplaires récoltés au moins et au plus, c la durée en
     * millisecondes. Atelier : a les cases de la fenêtre de fabrication, b 0, c la chance de réussite en
     * remplissant toutes les cases.
     */
    record JobSkills(List<KnownJob> jobs) implements JobResponse {

        public JobSkills {
            jobs = List.copyOf(jobs);
        }

        public record KnownJob(int jobId, List<Skill> skills) {
            public KnownJob {
                skills = List.copyOf(skills);
            }
        }

        public record Skill(int skillId, int first, int second, int third) {
        }

        @Override
        public String encode() {
            StringBuilder packet = new StringBuilder("JS");
            for (KnownJob job : jobs) {
                packet.append('|').append(job.jobId()).append(';');
                for (int index = 0; index < job.skills().size(); index++) {
                    Skill skill = job.skills().get(index);
                    packet.append(index == 0 ? "" : ",").append(skill.skillId()).append('~').append(skill.first())
                            .append('~').append(skill.second()).append("~0~").append(skill.third());
                }
            }
            return packet.toString();
        }
    }

    /** JX|métier;niveau;xp du niveau;xp;xp du niveau suivant;|… : niveau et expérience de chaque métier. */
    record JobExperience(List<Progress> jobs) implements JobResponse {

        public JobExperience {
            jobs = List.copyOf(jobs);
        }

        public record Progress(int jobId, int level, long floor, long experience, long ceiling) {
        }

        @Override
        public String encode() {
            StringBuilder packet = new StringBuilder("JX");
            jobs.forEach(job -> packet.append('|').append(job.jobId()).append(';').append(job.level()).append(';')
                    .append(job.floor()).append(';').append(job.experience()).append(';').append(job.ceiling())
                    .append(';'));
            return packet.toString();
        }
    }

    /**
     * JO&lt;place&gt;|options|cases minimales : options d'artisan d'un métier, désigné par sa place dans le livre
     * des métiers.
     */
    record JobOptions(int index, int options, int minSlots) implements JobResponse {
        @Override
        public String encode() {
            return "JO" + index + '|' + options + '|' + minSlots;
        }
    }

    /** JN&lt;métier&gt;|niveau : fenêtre « Ton métier %1 passe niveau %2. ». */
    record JobLevelReached(int jobId, int level) implements JobResponse {
        @Override
        public String encode() {
            return "JN" + jobId + '|' + level;
        }
    }

    /** JR&lt;métier&gt; : le métier est retiré du livre (« Tu as désappris le métier %1. »). */
    record JobRemoved(int jobId) implements JobResponse {
        @Override
        public String encode() {
            return "JR" + jobId;
        }
    }
}
