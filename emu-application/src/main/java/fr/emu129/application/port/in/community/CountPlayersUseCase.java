package fr.emu129.application.port.in.community;

/** L'affluence du serveur, montrée à tous sur le site : un nombre, jamais qui joue. */
public interface CountPlayersUseCase {

    /** Les joueurs en jeu, sans les maîtres du jeu. */
    int players();
}
