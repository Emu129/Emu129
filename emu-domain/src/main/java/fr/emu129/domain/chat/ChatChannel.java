package fr.emu129.domain.chat;

/** Canaux de discussion de la 1.29. */
public enum ChatChannel {
    /** Général : tous les joueurs présents sur la carte. */
    MAP,
    /** Commerce : tous les joueurs connectés. */
    TRADE,
    /** Recrutement : tous les joueurs connectés. */
    RECRUITMENT,
    /** Alignement : les joueurs du même alignement. */
    ALIGNMENT,
    /** Groupe. */
    PARTY,
    /** Guilde. */
    GUILD,
    /** Équipe, en combat. */
    TEAM,
    /** Administrateurs (maîtres du jeu) connectés. */
    ADMIN,
    /** Joueurs VIP connectés. */
    VIP,
    /** Message privé à un joueur, désigné par son nom. */
    PRIVATE
}
