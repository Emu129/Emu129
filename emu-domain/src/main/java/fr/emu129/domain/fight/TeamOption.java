package fr.emu129.domain.fight;

/** Ce que le meneur d'une équipe règle pendant le placement ; les épées le montrent sur la carte. */
public enum TeamOption {

    /** Plus personne ne rejoint l'équipe. */
    CLOSED,
    /** Seuls les membres du groupe du meneur la rejoignent. */
    PARTY_ONLY,
    /** L'équipe appelle à l'aide. */
    HELP_WANTED
}
