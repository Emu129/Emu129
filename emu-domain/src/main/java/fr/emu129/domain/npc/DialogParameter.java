package fr.emu129.domain.npc;

/** Valeur que le serveur insère dans le texte d'une question (le client remplace %1, %2…). */
public enum DialogParameter {

    /** Nom du personnage qui parle au PNJ. */
    PLAYER_NAME,

    /** Prix d'une consultation du coffre en banque : un kama par objet différent qu'il contient. */
    BANK_COST,

    /** Kamas que contient la cagnotte mise en jeu par l'une des réponses. */
    JACKPOT,

    /** Minutes avant le retour du Dark Vlad. */
    DARK_VLAD_RETURN
}
