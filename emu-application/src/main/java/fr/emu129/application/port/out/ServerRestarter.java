package fr.emu129.application.port.out;

/** Arrête ce serveur de jeu comme à l'ordinaire, personnages enregistrés ; le lanceur le redémarre aussitôt. */
public interface ServerRestarter {

    /** Rend la main tout de suite : l'arrêt se fait sur un autre fil. */
    void restart();
}
