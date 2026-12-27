package fr.emu129.domain.quest;

import java.util.Arrays;
import java.util.Optional;

/**
 * Types d'objectif de quête, numérotés comme dans le fichier lang « quests » du client (Q.t), qui en tire la phrase
 * affichée dans le journal.
 */
public enum ObjectiveType {

    /** « #1 » : texte libre, validé par un dialogue. */
    FREE_TEXT(0),
    /** « Aller voir #1 ». */
    TALK_TO_NPC(1),
    /** « Montrer à #1 : #3 #2 » : le PNJ regarde les objets sans les prendre. */
    SHOW_ITEM(2),
    /** « Ramener à #1 : x#3 #2 » : le PNJ prend les objets. */
    BRING_ITEM(3),
    /** « Découvrir la carte #1 ». */
    DISCOVER_MAP(4),
    /** « Découvrir la zone #1 ». */
    DISCOVER_AREA(5),
    /** « Vaincre x#2 #1 en un seul combat ». */
    DEFEAT_IN_ONE_FIGHT(6),
    /** « Monstre à vaincre : #1 ». */
    DEFEAT_MONSTER(7),
    /** « Utiliser : #1 ». */
    USE_ITEM(8),
    /** « Retourner voir #1 » : seulement une fois les autres objectifs de l'étape remplis. */
    RETURN_TO_NPC(9),
    /** « Escorter #1 #2 ». */
    ESCORT(10),
    /** « Vaincre un joueur en défi #1 » : l'adversaire que propose le PNJ, s'il y en a un, compte aussi. */
    DUEL_PLAYER(11),
    /** « Rapporter #3 âme de #2 à #1. ». */
    BRING_SOULS(12),
    /** « Eliminer #1. ». */
    ELIMINATE(13),
    /** Perdre un combat contre un monstre : le client n'en connaît que le texte libre. */
    LOSE_FIGHT(100);

    private final int code;

    ObjectiveType(int code) {
        this.code = code;
    }

    public int code() {
        return code;
    }

    public static Optional<ObjectiveType> fromCode(int code) {
        return Arrays.stream(values()).filter(type -> type.code == code).findFirst();
    }

    /** Objets à remettre (ou à montrer) au PNJ de l'objectif. */
    public boolean asksForItems() {
        return this == SHOW_ITEM || this == BRING_ITEM;
    }

    /** Une carte, ou une carte de la zone, où arriver. */
    public boolean asksForDiscovery() {
        return this == DISCOVER_MAP || this == DISCOVER_AREA;
    }

    /** Monstres à vaincre au combat. */
    public boolean asksForVictory() {
        return this == DEFEAT_IN_ONE_FIGHT || this == DEFEAT_MONSTER || this == ELIMINATE || this == DUEL_PLAYER;
    }
}
