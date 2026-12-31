package fr.emu129.domain.ai.behavior;

/** Les grandes façons de jouer un tour. */
public enum BehaviorKind {
    /** Fonce au contact et frappe ; avance par le vrai chemin, quitte à contourner un allié. */
    MELEE,
    /** Frappe de loin : va jusqu'à une case d'où ses sorts portent, puis recule sans sortir de leur portée. */
    RANGED,
    /** Soigne et renforce ses alliés d'abord, frappe ensuite, sans aller au contact. */
    SUPPORT,
    /** Soigne ses alliés dès qu'ils sont entamés, les renforce, puis frappe de loin et reste à l'abri. */
    HEALER,
    /** Protège les siens, puis va au contact pour retenir les ennemis, et frappe. */
    GUARDIAN,
    /** Invoque et renforce, en restant loin des ennemis. */
    SUMMONER,
    /** Frappe puis fuit, comme un tofu : approche au plus court, frappe, et repart loin avec les PM qui restent. */
    HIT_AND_RUN,
    /** Fuyard : frappe s'il le peut de là où il est, puis s'éloigne le plus possible. */
    COWARD,
    /** Bombe : se charge sur place tour après tour, puis explose. */
    TIME_BOMB,
    /** Glouton : dévore au hasard un allié ou un ennemi à sa portée, sinon va vers les ennemis. */
    DEVOURER,
    /** Prédateur : attire ses ennemis à lui et les dévore ; il épargne ses alliés. */
    PREDATOR,
    /** Passeur : passe son tour sans rien faire. */
    PASSIVE
}
