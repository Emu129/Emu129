package fr.emu129.domain.fight.challenge;

/**
 * Ce qu'une équipe sait faire, quand un challenge l'interdit ou l'exige : l'interdire à qui n'en est pas capable
 * serait gagné d'avance, l'exiger serait impossible.
 */
public enum Ability {
    REMOVE_ACTION_POINTS,
    REMOVE_MOVEMENT_POINTS,
    REMOVE_RANGE,
    /** Soigner quelqu'un, soi-même ou un autre. */
    HEAL,
    /** Se soigner soi-même. */
    HEAL_ONESELF,
    /** Blesser avec un sort. */
    HURT_WITH_SPELL,
    /** Blesser avec l'arme portée. */
    HURT_WITH_WEAPON,
    /** Blesser autrement que par un coup direct : piège, glyphe, poison, poussée, renvoi ou invocation. */
    HURT_INDIRECTLY,
    /** Frapper dans au moins deux éléments. */
    CHANGE_ELEMENT,
    /** Chacun peut finir son tour sans un PA de reste. */
    SPEND_ALL_ACTION_POINTS
}
