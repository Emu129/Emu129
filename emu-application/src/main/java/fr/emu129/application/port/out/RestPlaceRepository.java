package fr.emu129.application.port.out;

/** Cartes où l'on se repose mieux qu'ailleurs, d'après la base monde. */
@FunctionalInterface
public interface RestPlaceRepository {

    /** Vrai dans une maison ou une taverne. */
    boolean isComfortable(int mapId);
}
