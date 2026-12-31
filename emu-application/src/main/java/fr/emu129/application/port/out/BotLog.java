package fr.emu129.application.port.out;

/** Ce que l'exploitant doit savoir des bots : démarrages, arrêts et erreurs. */
public interface BotLog {

    /** Les bots sont demandés : ils arrivent peu à peu. */
    void started(int target);

    /** Tous ont quitté le jeu. */
    void stopped(int removed);

    /** Ce bot a échoué dans ce qu'il faisait : il quitte le jeu. */
    void failed(String botName, RuntimeException failure);

    /** L'outil de suivi des bugs n'a pas répondu : les anomalies attendent. */
    void reportFailed(RuntimeException failure);
}
