package fr.emu129.application.port.out;

/** Les messages du jeu sur les dragodindes, dont le client a le texte. */
public enum MountMessage {
    STABLE_FULL,
    PARK_FULL,
    /** Elle est trop jeune pour qu'on la monte. */
    TOO_YOUNG_TO_RIDE,
    /** Épuisée ou sans énergie : on ne la monte pas. */
    EXHAUSTED,
    /** Épuisée en chemin : elle refuse de porter son cavalier plus loin. */
    REFUSES_TO_CARRY,
    /** Elle a apprécié son repas. */
    ENJOYED_MEAL,
    /** Elle ne mange pas de ça. */
    REFUSES_FOOD,
    /** Les objets d'un enclos de la cité ne se retirent pas. */
    PUBLIC_PARK_UNCHANGEABLE,
    /** Une femelle vient de mettre bas. */
    ONE_BIRTH,
    /** Paramètre : le nombre de petits. */
    SEVERAL_BIRTHS,
    /** Le joueur est venu trop tard : les petits n'ont pas survécu. */
    LITTER_LOST,
    /** Paramètres : son nom, les coordonnées de l'enclos. */
    WILD_MALE_FLED,
    /** Paramètre : son nom. */
    WILD_FEMALE_FLED
}
