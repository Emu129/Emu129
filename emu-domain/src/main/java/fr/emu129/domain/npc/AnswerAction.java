package fr.emu129.domain.npc;

import java.util.Objects;

import fr.emu129.domain.character.MapPosition;

/** Ce que déclenche une réponse choisie dans un dialogue. */
public sealed interface AnswerAction {

    /** Le PNJ enchaîne sur une autre question. */
    record AskQuestion(int questionId) implements AnswerAction {
    }

    /** Le joueur est envoyé ailleurs (porte, passeur, entrée de donjon…). */
    record Teleport(MapPosition destination) implements AnswerAction {

        public Teleport {
            Objects.requireNonNull(destination, "destination");
        }
    }

    /** Le dialogue se ferme. */
    record EndDialog() implements AnswerAction {
    }

    /** Le PNJ donne des objets ; le dialogue continue avec l'effet suivant. */
    record GiveItem(int templateId, int quantity) implements AnswerAction {

        public GiveItem {
            if (quantity <= 0) {
                throw new IllegalArgumentException("Quantity must be positive: " + quantity);
            }
        }
    }

    /** Le PNJ donne des kamas ; le dialogue continue avec l'effet suivant. */
    record GiveKamas(long amount) implements AnswerAction {

        public GiveKamas {
            if (amount <= 0) {
                throw new IllegalArgumentException("Amount must be positive: " + amount);
            }
        }
    }

    /** Le banquier ouvre le coffre du joueur ; le dialogue se ferme. */
    record OpenBank() implements AnswerAction {
    }

    /** Le maître de métier apprend ce métier au joueur, s'il le peut, avant les autres effets de la réponse. */
    record LearnJob(int jobId) implements AnswerAction {
        public LearnJob {
            if (jobId <= 0) {
                throw new IllegalArgumentException("Invalid job id: " + jobId);
            }
        }
    }

    /** Le PNJ donne de l'expérience ; le dialogue continue avec l'effet suivant. */
    record GiveExperience(long amount) implements AnswerAction {
        public GiveExperience {
            if (amount <= 0) {
                throw new IllegalArgumentException("Amount must be positive: " + amount);
            }
        }
    }

    /** Le joueur commence cette quête, s'il ne l'a jamais commencée ; le dialogue continue. */
    record StartQuest(int questId) implements AnswerAction {
    }

    /** Cet objectif de quête est rempli, si le joueur en est là ; le dialogue continue. */
    record CompleteObjective(int objectiveId) implements AnswerAction {
    }
}
