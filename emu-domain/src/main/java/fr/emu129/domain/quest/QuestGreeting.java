package fr.emu129.domain.quest;

import java.util.Objects;

import fr.emu129.domain.item.ItemConditions;

/**
 * Question par laquelle un PNJ accueille le joueur selon où il en est d'une quête, à la place de son accueil
 * habituel. Les accueils d'un PNJ sont essayés dans l'ordre : le premier qui convient l'emporte.
 *
 * @param audience à qui cet accueil est réservé
 */
public record QuestGreeting(int questId, When when, int questionId, Audience audience) {

    public QuestGreeting {
        Objects.requireNonNull(when, "when");
        Objects.requireNonNull(audience, "audience");
    }

    /** Accueil sans autre condition que l'avancement de la quête. */
    public QuestGreeting(int questId, When when, int questionId) {
        this(questId, when, questionId, Audience.EVERYONE);
    }

    /**
     * Conditions d'un accueil, en plus de l'avancement de la quête. Un champ à 0 n'en pose aucune.
     *
     * @param stepId          étape où en est le joueur
     * @param breedId         classe du personnage
     * @param minLevel        niveau à partir duquel il est accueilli ainsi
     * @param itemTemplateId  objet qu'il porte
     * @param mapId           carte où se trouve le PNJ
     * @param finishedQuestId quête qu'il a terminée
     * @param conditions      autres conditions, écrites comme celles des objets : son camp, par exemple
     */
    public record Audience(int stepId, int breedId, int minLevel, int itemTemplateId, int mapId,
                           int finishedQuestId, ItemConditions conditions) {

        public static final Audience EVERYONE = new Audience(0, 0, 0, 0, 0, 0);

        public Audience {
            Objects.requireNonNull(conditions, "conditions");
        }

        public Audience(int stepId, int breedId, int minLevel, int itemTemplateId, int mapId, int finishedQuestId) {
            this(stepId, breedId, minLevel, itemTemplateId, mapId, finishedQuestId, ItemConditions.NONE);
        }
    }

    /** Situation du joueur dans la quête. */
    public enum When {
        /** Il ne l'a jamais commencée. */
        AVAILABLE,
        /** Il l'a en cours et vient de remettre au PNJ tous les objets que l'étape lui demande. */
        ITEMS_BROUGHT,
        /** Il vient de remplir un objectif de la quête en abordant ce PNJ, qui l'attendait. */
        VISITED,
        /** Il l'a en cours. */
        ONGOING,
        /** Il l'a terminée. */
        FINISHED
    }
}
