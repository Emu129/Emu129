package fr.emu129.application.port.in.world;

/**
 * Aligne la base monde sur les fichiers de cartes du client : une carte que le client ne peut pas
 * ouvrir le bloquerait au chargement.
 */
public interface SynchronizeClientMapsUseCase {

    ClientMapsSynchronization synchronize();
}
