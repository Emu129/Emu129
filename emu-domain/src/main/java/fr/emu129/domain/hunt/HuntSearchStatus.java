package fr.emu129.domain.hunt;

/** Où en est la recherche d'une cible. */
public enum HuntSearchStatus {
    NOT_SEARCHING,
    WAITING_FOR_TARGET,
    /** Une cible lui est réservée une minute, le temps qu'il accepte. */
    TARGET_FOUND,
    /** Il n'a pas accepté à temps : la recherche s'arrête. */
    TIMED_OUT,
    LEFT,
    STARTED
}
