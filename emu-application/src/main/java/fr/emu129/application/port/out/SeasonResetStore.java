package fr.emu129.application.port.out;

/** Les serveurs de jeu à remettre à zéro à leur prochain démarrage. */
public interface SeasonResetStore {

    void request(int serverId);

    void cancel(int serverId);
}
