package fr.emu129.domain.quest;

import java.util.Objects;

/**
 * Objectif d'une étape de quête. Le texte vient du client (Q.o) : le serveur ne garde que ce qu'il faut pour le
 * valider. Un champ sans objet vaut 0.
 *
 * @param npcId          PNJ à voir, à qui montrer ou rapporter des objets
 * @param itemTemplateId objet à montrer, rapporter ou utiliser
 * @param monsterId      monstre à vaincre
 * @param quantity       nombre d'objets à rapporter ou de monstres à vaincre (au moins 1)
 * @param mapId          carte à découvrir
 */
public record QuestObjective(int id, ObjectiveType type, int npcId, int itemTemplateId, int monsterId,
                             int quantity, int mapId) {

    public QuestObjective {
        Objects.requireNonNull(type, "type");
        if (id <= 0) {
            throw new IllegalArgumentException("Invalid objective id: " + id);
        }
        quantity = Math.max(1, quantity);
    }

    public static QuestObjective talkTo(int id, int npcId) {
        return new QuestObjective(id, ObjectiveType.TALK_TO_NPC, npcId, 0, 0, 1, 0);
    }

    public static QuestObjective bring(int id, int npcId, int itemTemplateId, int quantity) {
        return new QuestObjective(id, ObjectiveType.BRING_ITEM, npcId, itemTemplateId, 0, quantity, 0);
    }

    public static QuestObjective defeat(int id, int monsterId, int quantity) {
        return new QuestObjective(id, ObjectiveType.DEFEAT_IN_ONE_FIGHT, 0, 0, monsterId, quantity, 0);
    }

    public static QuestObjective discover(int id, int mapId) {
        return new QuestObjective(id, ObjectiveType.DISCOVER_MAP, 0, 0, 0, 1, mapId);
    }
}
