package fr.emu129.domain.quest;

import java.util.Objects;

/**
 * Question par laquelle un PNJ accueille le joueur selon où il en est d'une quête, à la place de son accueil
 * habituel. Les accueils d'un PNJ sont essayés dans l'ordre : le premier qui convient l'emporte.
 */
public record QuestGreeting(int questId, When when, int questionId) {

    public QuestGreeting {
        Objects.requireNonNull(when, "when");
    }

    /** Situation du joueur dans la quête. */
    public enum When {
        /** Il ne l'a jamais commencée. */
        AVAILABLE,
        /** Il l'a en cours et vient de remettre au PNJ tous les objets que l'étape lui demande. */
        ITEMS_BROUGHT,
        /** Il l'a en cours. */
        ONGOING,
        /** Il l'a terminée. */
        FINISHED
    }
}
