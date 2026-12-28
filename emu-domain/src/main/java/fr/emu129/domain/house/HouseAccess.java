package fr.emu129.domain.house;

/** Ce qui attend un visiteur devant une porte ou un coffre. */
public enum HouseAccess {
    OPEN,
    /** Il lui faut le code. */
    LOCKED,
    /** Réservé à la guilde du propriétaire : le code n'y changerait rien. */
    FORBIDDEN
}
