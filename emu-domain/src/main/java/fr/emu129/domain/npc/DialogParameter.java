package fr.emu129.domain.npc;

/** Valeur que le serveur insère dans le texte d'une question (le client remplace %1, %2…). */
public enum DialogParameter {

    /** Nom du personnage qui parle au PNJ. */
    PLAYER_NAME,

    /** Prix d'accès à la banque : gratuit tant que l'inventaire n'existe pas. */
    BANK_COST
}
