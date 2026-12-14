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

    /** Action prévue par les données mais pas encore gérée (objets, kamas, métiers…) : elle est ignorée. */
    record NotSupported(int type, String arguments) implements AnswerAction {

        public NotSupported {
            Objects.requireNonNull(arguments, "arguments");
        }
    }
}
