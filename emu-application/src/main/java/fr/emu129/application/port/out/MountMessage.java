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
    WILD_FEMALE_FLED,
    /** L'enclos est à une autre guilde. */
    WRONG_GUILD,
    /** Sa guilde ne lui a pas donné ce droit. */
    MISSING_RIGHT,
    /** On ne touche pas aux objets de l'enclos d'une autre guilde. */
    PARK_NOT_YOURS,
    PUBLIC_PARK_NOT_SOLD,
    /** Seule la guilde qui possède l'enclos le vend. */
    PARK_NOT_YOURS_TO_SELL,
    PUBLIC_PARK_NOT_BOUGHT,
    PARK_NOT_FOR_SALE,
    /** Seul le meneur achète des enclos. */
    LEADER_BUYS,
    /** Une guilde a un enclos par tranche de dix niveaux. */
    PARK_LIMIT,
    NOT_ENOUGH_KAMAS,
    GUILD_REQUIRED,
    OUT_OF_PARK_POTION,
    /** L'enclos où elle était en liberté est vendu. Paramètre : son nom. */
    STABLED_BY_SALE,
    /** Un membre de la guilde l'a remise à l'étable. Paramètres : son nom, l'enclos, qui l'a fait. */
    STABLED_BY_GUILDMATE
}
