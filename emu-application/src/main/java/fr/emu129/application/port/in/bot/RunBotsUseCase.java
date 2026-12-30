package fr.emu129.application.port.in.bot;

/** Faire vivre les bots. */
public interface RunBotsUseCase {

    /** Un battement : chacun continue ce qu'il fait, d'autres arrivent ou s'en vont. */
    void tick();

    /** Tous quittent le jeu, à l'arrêt du serveur. */
    void stop();
}
