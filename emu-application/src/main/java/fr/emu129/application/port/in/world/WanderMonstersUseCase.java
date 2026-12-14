package fr.emu129.application.port.in.world;

/** Fait se promener les groupes de monstres des cartes où se trouve au moins un joueur. */
public interface WanderMonstersUseCase {

    /** @return nombre de groupes qui ont bougé */
    int wander();
}
