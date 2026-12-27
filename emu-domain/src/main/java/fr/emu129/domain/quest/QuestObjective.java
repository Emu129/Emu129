package fr.emu129.domain.quest;

import java.util.Objects;
import java.util.Set;

import fr.emu129.domain.character.Breed;

/**
 * Objectif d'une étape de quête. Le texte vient du client (Q.o) : le serveur ne garde que ce qu'il faut pour le
 * valider. Un champ sans objet vaut 0.
 *
 * @param npcId          PNJ à voir, à qui montrer ou rapporter des objets
 * @param itemTemplateId objet à montrer, rapporter ou utiliser, ou à laisser sur la carte à découvrir
 * @param monsterId      monstre à vaincre
 * @param quantity       nombre d'objets à rapporter ou de monstres à vaincre (au moins 1)
 * @param mapIds         cartes à découvrir : arriver sur l'une d'elles suffit
 * @param breedId        classe à qui l'objectif est réservé ; 0 pour toutes
 * @param foundItemId    objet que l'on trouve en arrivant sur l'une de ces cartes, en quantité demandée ; 0 pour aucun
 */
public record QuestObjective(int id, ObjectiveType type, int npcId, int itemTemplateId, int monsterId,
                             int quantity, Set<Integer> mapIds, int breedId, int foundItemId) {

    public QuestObjective {
        Objects.requireNonNull(type, "type");
        if (id <= 0) {
            throw new IllegalArgumentException("Invalid objective id: " + id);
        }
        quantity = Math.max(1, quantity);
        mapIds = Set.copyOf(mapIds);
    }

    /** Objectif qui ne fait trouver aucun objet. */
    public QuestObjective(int id, ObjectiveType type, int npcId, int itemTemplateId, int monsterId, int quantity,
                          Set<Integer> mapIds, int breedId) {
        this(id, type, npcId, itemTemplateId, monsterId, quantity, mapIds, breedId, 0);
    }

    /** Objectif de toutes les classes, sans carte à découvrir. */
    public QuestObjective(int id, ObjectiveType type, int npcId, int itemTemplateId, int monsterId, int quantity) {
        this(id, type, npcId, itemTemplateId, monsterId, quantity, Set.of(), 0);
    }

    public boolean concerns(Breed breed) {
        return breedId == 0 || breedId == breed.id();
    }

    public static QuestObjective talkTo(int id, int npcId) {
        return new QuestObjective(id, ObjectiveType.TALK_TO_NPC, npcId, 0, 0, 1);
    }

    public static QuestObjective bring(int id, int npcId, int itemTemplateId, int quantity) {
        return new QuestObjective(id, ObjectiveType.BRING_ITEM, npcId, itemTemplateId, 0, quantity);
    }

    public static QuestObjective defeat(int id, int monsterId, int quantity) {
        return new QuestObjective(id, ObjectiveType.DEFEAT_IN_ONE_FIGHT, 0, 0, monsterId, quantity);
    }

    public static QuestObjective discover(int id, int mapId) {
        return new QuestObjective(id, ObjectiveType.DISCOVER_MAP, 0, 0, 0, 1, Set.of(mapId), 0);
    }
}
