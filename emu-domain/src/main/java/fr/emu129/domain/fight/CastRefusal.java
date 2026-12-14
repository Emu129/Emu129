package fr.emu129.domain.fight;

/** Pourquoi un sort ne peut pas être lancé. */
public enum CastRefusal {
    NOT_YOUR_TURN,
    BUSY,
    UNKNOWN_SPELL,
    STATE,
    NOT_ENOUGH_ACTION_POINTS,
    INVALID_CELL,
    OUT_OF_RANGE,
    NOT_IN_LINE,
    CELL_NOT_FREE,
    NO_LINE_OF_SIGHT,
    COOLDOWN,
    TOO_MANY_CASTS,
    TOO_MANY_ON_TARGET
}
